package com.Oiokart.Dev.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.Oiokart.Dev.data.Profile
import com.Oiokart.Dev.data.Validate
import com.Oiokart.Dev.ui.components.ButtonKind
import com.Oiokart.Dev.ui.components.Glyphs
import com.Oiokart.Dev.ui.components.OiokartMark
import com.Oiokart.Dev.ui.components.PixelButton
import com.Oiokart.Dev.ui.components.PixelDialog
import com.Oiokart.Dev.ui.components.PixelField
import com.Oiokart.Dev.ui.components.PixelIcon
import com.Oiokart.Dev.ui.components.StrengthMeter
import com.Oiokart.Dev.ui.theme.PixelL
import kotlinx.coroutines.launch

/**
 * First-run popup. It cannot be dismissed: welcome, then a profile form (name, email, password), then a short
 * confirmation. Nothing is stored until the form is valid, and nothing leaves the device.
 *
 * [onSubmit] saves the profile (off the main thread) and returns it. [onFinished] runs when the person taps
 * "Start creating", which is when the app swaps the popup for the studio.
 */
@Composable
fun OnboardingDialog(
    onSubmit: suspend (name: String, email: String, password: String) -> Profile,
    onFinished: (Profile) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var created by remember { mutableStateOf<Profile?>(null) }

    PixelDialog(onDismiss = null) {
        StepBar(step)
        Spacer(Modifier.height(20.dp))
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(120)))
            },
            label = "onboardingStep",
        ) { s ->
            when (s) {
                0 -> WelcomeStep(onNext = { step = 1 })
                1 -> ProfileStep(
                    onBack = { step = 0 },
                    onSubmit = onSubmit,
                    onSaved = { profile ->
                        created = profile
                        step = 2
                    },
                )
                else -> DoneStep(
                    profile = created,
                    onFinish = { created?.let(onFinished) },
                )
            }
        }
    }
}

/** Three segments that fill as you move through the steps. It is a real sequence, so it earns the space. */
@Composable
private fun StepBar(step: Int) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Step ${step + 1} of 3" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(3) { i ->
            val c by animateColorAsState(
                targetValue = if (i <= step) cs.primary else cs.outlineVariant,
                animationSpec = tween(240),
                label = "stepSegment$i",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(c),
            )
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    val build = remember { Animatable(0f) }
    LaunchedEffect(Unit) { build.animateTo(1f, tween(800, easing = LinearEasing)) }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        OiokartMark(Modifier.size(88.dp), progress = build.value)
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Welcome to Oiokart",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Sketch, design and make art, whether it's your first drawing or your thousandth.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Set up a profile to get started. It stays on this device, and there is nothing to sign in to.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        PixelButton("Create my profile", onNext, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ProfileStep(
    onBack: () -> Unit,
    onSubmit: suspend (String, String, String) -> Profile,
    onSaved: (Profile) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val nameError = if (attempted) Validate.name(name) else null
    val emailError = if (attempted) Validate.email(email) else null
    val passwordError = if (attempted) Validate.password(password) else null
    val score = Validate.strength(password)

    fun submit() {
        attempted = true
        if (saving) return
        if (Validate.name(name) != null || Validate.email(email) != null || Validate.password(password) != null) return
        saving = true
        saveError = null
        scope.launch {
            try {
                val profile = onSubmit(name.trim(), email.trim(), password)
                saving = false
                onSaved(profile)
            } catch (e: Exception) {
                saving = false
                saveError = "Couldn't save your profile. Try again."
            }
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Create your profile", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Your name appears in the app. Your password protects changes to your profile.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PixelField(
            label = "Name",
            value = name,
            onValueChange = { name = it },
            error = nameError,
            capitalization = KeyboardCapitalization.Words,
        )
        PixelField(
            label = "Email",
            value = email,
            onValueChange = { email = it },
            error = emailError,
            keyboardType = KeyboardType.Email,
        )
        Column {
            PixelField(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                error = passwordError,
                hint = if (password.isEmpty()) "At least 8 characters" else Validate.strengthLabel(score),
                password = true,
                imeAction = ImeAction.Done,
                onDone = { submit() },
            )
            Spacer(Modifier.height(8.dp))
            StrengthMeter(score)
        }
        if (saveError != null) {
            Text(saveError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PixelButton(
                text = if (saving) "Saving…" else "Continue",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
            )
            PixelButton("Back", onBack, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet, enabled = !saving)
        }
    }
}

@Composable
private fun DoneStep(profile: Profile?, onFinish: () -> Unit) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }
    val first = profile?.name?.trim()?.substringBefore(' ').orEmpty()
    val cs = MaterialTheme.colorScheme

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .clip(PixelL)
                .background(cs.primary),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(Glyphs.Check, tint = cs.onPrimary, iconSize = 48.dp)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (first.isNotEmpty()) "You're in, $first." else "You're in.",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Your profile is saved on this device. Time to make something.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        PixelButton("Start creating", onFinish, Modifier.fillMaxWidth())
    }
}
