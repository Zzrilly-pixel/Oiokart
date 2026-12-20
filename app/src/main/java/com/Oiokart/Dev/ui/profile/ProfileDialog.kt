package com.Oiokart.Dev.ui.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.Oiokart.Dev.data.Profile
import com.Oiokart.Dev.data.Validate
import com.Oiokart.Dev.ui.components.ButtonKind
import com.Oiokart.Dev.ui.components.Glyphs
import com.Oiokart.Dev.ui.components.PixelButton
import com.Oiokart.Dev.ui.components.PixelDialog
import com.Oiokart.Dev.ui.components.PixelField
import com.Oiokart.Dev.ui.components.PixelIcon
import com.Oiokart.Dev.ui.components.StrengthMeter
import com.Oiokart.Dev.ui.theme.PixelL
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private enum class Mode { View, Edit, Erase }

/**
 * Shows the profile. Editing needs the current password; erasing does not, so a forgotten password
 * is never a dead end. [onSave] returns null when the current password is wrong.
 */
@Composable
fun ProfileDialog(
    profile: Profile,
    onSave: suspend (name: String, email: String, newPassword: String?, currentPassword: String) -> Profile?,
    onErase: () -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf(Mode.View) }

    PixelDialog(onDismiss) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "profileMode",
        ) { m ->
            when (m) {
                Mode.View -> ViewMode(
                    profile = profile,
                    onEdit = { mode = Mode.Edit },
                    onErase = { mode = Mode.Erase },
                    onClose = onDismiss,
                )
                Mode.Edit -> EditMode(
                    profile = profile,
                    onSave = onSave,
                    onDone = { mode = Mode.View },
                )
                Mode.Erase -> EraseMode(
                    onConfirm = onErase,
                    onCancel = { mode = Mode.View },
                )
            }
        }
    }
}

@Composable
private fun ViewMode(profile: Profile, onEdit: () -> Unit, onErase: () -> Unit, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val since = remember(profile.createdAt) {
        if (profile.createdAt > 0L) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(profile.createdAt)) else ""
    }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(PixelL)
                    .background(cs.primary),
                contentAlignment = Alignment.Center,
            ) {
                val initial = profile.name.trim().firstOrNull()?.uppercaseChar()
                if (initial != null) {
                    Text(initial.toString(), color = cs.onPrimary, style = MaterialTheme.typography.headlineMedium)
                } else {
                    PixelIcon(Glyphs.User, tint = cs.onPrimary, iconSize = 32.dp)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
        if (since.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("Profile created $since", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Stored only on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(22.dp))
        PixelButton("Done", onClose, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        PixelButton("Edit profile", onEdit, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
        Spacer(Modifier.height(4.dp))
        PixelButton("Erase profile", onErase, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
    }
}

@Composable
private fun EditMode(
    profile: Profile,
    onSave: suspend (String, String, String?, String) -> Profile?,
    onDone: () -> Unit,
) {
    var name by remember { mutableStateOf(profile.name) }
    var email by remember { mutableStateOf(profile.email) }
    var newPassword by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var wrongPassword by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val nameError = if (attempted) Validate.name(name) else null
    val emailError = if (attempted) Validate.email(email) else null
    val newError = if (attempted && newPassword.isNotEmpty()) Validate.password(newPassword) else null
    val currentError = when {
        wrongPassword -> "That password doesn't match"
        attempted && current.isEmpty() -> "Enter your current password to save changes"
        else -> null
    }

    fun submit() {
        attempted = true
        wrongPassword = false
        if (saving) return
        val invalid = Validate.name(name) != null ||
            Validate.email(email) != null ||
            (newPassword.isNotEmpty() && Validate.password(newPassword) != null) ||
            current.isEmpty()
        if (invalid) return
        saving = true
        saveError = null
        scope.launch {
            try {
                val result = onSave(name.trim(), email.trim(), newPassword.ifEmpty { null }, current)
                saving = false
                if (result == null) wrongPassword = true else onDone()
            } catch (e: Exception) {
                saving = false
                saveError = "Couldn't save your changes. Try again."
            }
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Edit profile", style = MaterialTheme.typography.titleLarge)
        PixelField("Name", name, { name = it }, error = nameError, capitalization = KeyboardCapitalization.Words)
        PixelField("Email", email, { email = it }, error = emailError, keyboardType = KeyboardType.Email)
        Column {
            PixelField(
                label = "New password (optional)",
                value = newPassword,
                onValueChange = { newPassword = it },
                error = newError,
                hint = if (newPassword.isEmpty()) "Leave blank to keep your current password" else Validate.strengthLabel(Validate.strength(newPassword)),
                password = true,
            )
            if (newPassword.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                StrengthMeter(Validate.strength(newPassword))
            }
        }
        PixelField(
            label = "Current password",
            value = current,
            onValueChange = {
                current = it
                wrongPassword = false
            },
            error = currentError,
            password = true,
            imeAction = ImeAction.Done,
            onDone = { submit() },
        )
        if (saveError != null) {
            Text(saveError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PixelButton(
                text = if (saving) "Saving…" else "Save changes",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
            )
            PixelButton("Cancel", onDone, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet, enabled = !saving)
        }
    }
}

@Composable
private fun EraseMode(onConfirm: () -> Unit, onCancel: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Erase your profile?", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "This removes your name, email and password from this device. You'll set up a new profile next time. Your drawing isn't affected.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        PixelButton("Erase profile", onConfirm, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
        Spacer(Modifier.height(8.dp))
        PixelButton("Keep profile", onCancel, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
    }
}
