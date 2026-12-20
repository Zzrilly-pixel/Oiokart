package com.Oiokart.Dev

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.Oiokart.Dev.data.Profile
import com.Oiokart.Dev.data.ProfileStore
import com.Oiokart.Dev.io.ProjectFile
import com.Oiokart.Dev.io.loadPhoto
import com.Oiokart.Dev.io.loadFont
import com.Oiokart.Dev.io.renderPage
import com.Oiokart.Dev.io.saveToGallery
import com.Oiokart.Dev.io.sharePage
import com.Oiokart.Dev.io.toImageBitmap
import com.Oiokart.Dev.ui.ToastHost
import com.Oiokart.Dev.ui.onboarding.OnboardingDialog
import com.Oiokart.Dev.ui.profile.ProfileDialog
import com.Oiokart.Dev.ui.splash.SplashScreen
import com.Oiokart.Dev.ui.studio.ConfirmDialog
import com.Oiokart.Dev.ui.studio.ProjectData
import com.Oiokart.Dev.ui.studio.StudioActions
import com.Oiokart.Dev.ui.studio.StudioScreen
import com.Oiokart.Dev.ui.studio.StudioState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OiokartApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ProfileStore(context) }
    val studio = remember { StudioState() }

    var profile by remember { mutableStateOf(store.load()) }
    var splash by remember { mutableStateOf(true) }
    var showProfile by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingProject by remember { mutableStateOf<ProjectData?>(null) }

    // ---- pickers ----

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { loadPhoto(context, uri) }
                if (loaded == null) {
                    message = "Couldn't open that picture."
                } else {
                    val photo = studio.newPhoto(loaded.toImageBitmap(), loaded.encoded, loaded.isPng)
                    studio.addPhoto(photo)
                    message = "Photo added. Drag to move, pinch to resize."
                }
            }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val font = withContext(Dispatchers.IO) { loadFont(context, uri) }
                if (font == null) {
                    message = "Couldn't import that font. Choose a valid TTF or OTF file under 16 MB."
                } else {
                    studio.applyImportedFont(font)
                    message = "Font imported: ${font.name}"
                }
            }
        }
    }

    val projectSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-oiokart"),
    ) { uri: Uri? ->
        if (uri != null) {
            val layers = studio.layers.toList()
            val format = studio.format
            val paper = studio.paper
            val guide = studio.guide
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ProjectFile.write(out, format, paper, guide, layers)
                        } != null
                    } catch (e: Exception) {
                        false
                    }
                }
                message = if (ok) "Project saved." else "Couldn't save the project file."
            }
        }
    }

    val projectOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val project = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { ProjectFile.read(it) }
                    } catch (e: Exception) {
                        null
                    }
                }
                when {
                    project == null -> message = "That file isn't an Oiokart project."
                    studio.isEmpty -> {
                        studio.replaceWith(project)
                        message = "Project opened."
                    }
                    else -> pendingProject = project
                }
            }
        }
    }

    // ---- actions the studio can ask for ----

    val actions = StudioActions(
        onSaveImage = {
            if (studio.isEmpty) {
                message = "Draw something first, then save it."
            } else {
                val layers = studio.layers.toList()
                val paper = studio.paper.color
                val format = studio.format
                scope.launch {
                    val where = withContext(Dispatchers.IO) { saveToGallery(context, renderPage(layers, paper, format)) }
                    message = if (where != null) "Saved to $where" else "Couldn't save the image."
                }
            }
        },
        onShareImage = {
            if (studio.isEmpty) {
                message = "Draw something first, then share it."
            } else {
                val layers = studio.layers.toList()
                val paper = studio.paper.color
                val format = studio.format
                scope.launch {
                    val bitmap = withContext(Dispatchers.IO) { renderPage(layers, paper, format) }
                    if (!sharePage(context, bitmap)) message = "Couldn't share the image."
                }
            }
        },
        onSaveProject = {
            if (studio.isEmpty) message = "Nothing to save yet." else projectSaver.launch("My drawing.oiokart")
        },
        onOpenProject = { projectOpener.launch(arrayOf("*/*")) },
        onAddPhoto = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onImportFont = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) },
        onOpenProfile = { showProfile = true },
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Crossfade(targetState = splash, animationSpec = tween(450), label = "splash") { isSplash ->
            if (isSplash) {
                SplashScreen(onFinished = { splash = false })
            } else {
                StudioScreen(studio, profile, actions)
            }
        }

        ToastHost(message = message, onDismiss = { message = null })

        // first run: a popup that cannot be skipped
        if (!splash && profile == null) {
            OnboardingDialog(
                onSubmit = { name, email, password ->
                    withContext(Dispatchers.Default) { store.create(name, email, password) }
                },
                onFinished = { created ->
                    profile = created
                    message = "Welcome, ${created.name.trim().substringBefore(' ')}."
                },
            )
        }

        val current = profile
        if (!splash && current != null && showProfile) {
            ProfileDialog(
                profile = current,
                onSave = { name, email, newPassword, currentPassword ->
                    withContext(Dispatchers.Default) {
                        if (store.verify(currentPassword)) store.update(name, email, newPassword) else null
                    }?.also { profile = it }
                },
                onErase = {
                    store.erase()
                    profile = null
                    showProfile = false
                },
                onDismiss = { showProfile = false },
            )
        }

        val incoming = pendingProject
        if (incoming != null) {
            ConfirmDialog(
                title = "Replace this drawing?",
                body = "Opening the project replaces what's on the canvas now. Save it first if you want to keep it.",
                confirmLabel = "Open project",
                dismissLabel = "Keep current drawing",
                onConfirm = {
                    studio.replaceWith(incoming)
                    message = "Project opened."
                },
                onDismiss = { pendingProject = null },
            )
        }
    }
}
