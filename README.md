<p align="center"><img src="social-preview.png" alt="Oiokart" width="640"></p>

# Oiokart

An art, design and sketching app for Android, for beginners and professionals.

- **Package:** `com.Oiokart.Dev`
- **Stack:** Kotlin, Jetpack Compose, no third-party libraries
- **Android:** 8.0 (API 26) and up, portrait and landscape

## What it does

| Area | Details |
| --- | --- |
| Draw | Pen, marker, eraser, line, rectangle, oval and editable text. Import TTF/OTF fonts, choose from 15 colours plus a custom colour picker, and adjust brush or text size. |
| Photos | Add a photo from your gallery, drag to move, pinch to resize. Photos sit under your ink so you can trace them. |
| Page | Square, 4:5, 9:16, 4:3 and 16:9 pages. Six paper colours. Grid, dots and ruled guides (guides are never exported). |
| Export | Save a 2000 px PNG to your gallery, or share it to any app. |
| Projects | Save a `.oiokart` project file with strokes, photos, text and imported fonts, and open it later to keep editing. |
| Profile | First launch shows a welcome popup and a profile form (name, email, password). Stored on the device only. |
| Design | Notched "pixel cut" shapes taken from the logo, pixel icons, spring animations, light and dark themes. |

## Get the APK

Every push to `main` builds a debug APK with GitHub Actions and publishes it on the **Releases** page.
Download `Oiokart-debug.apk`, open it on your phone and allow installs from your browser or file manager when Android asks.

## Build it yourself

```bash
./gradlew :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Needs JDK 17 and the Android SDK (API 34). Android Studio Koala or newer opens the project directly.

## Project layout

```
app/src/main/java/com/Oiokart/Dev/
  OiokartApp.kt         root: splash, studio, profile flow, file pickers
  data/                 ProfileStore (PBKDF2-hashed password), Validate
  io/Files.kt           PNG render, gallery save, share, photo import, .oiokart project files
  ui/theme/             colours from the logo, typography, PixelShape
  ui/components/        pixel icons, buttons, fields, dialog, logo mark
  ui/splash/            animated logo splash
  ui/onboarding/        first-run welcome + profile popup
  ui/profile/           view, edit (password-gated) and erase profile
  ui/studio/            model, renderer, drawing surface, docks, dialogs
tools/                  scripts that generate the icon set and brand art
store/                  512 px icon and 1024x500 feature graphic
Brand assets            social preview, logo, store graphics
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for the design decisions.

## Privacy

There is no account, no server and no analytics. The profile lives in the app's private storage, and the password is kept only as a salted PBKDF2 hash. Photos you add are read through the system photo picker, so the app never asks for storage permission.

## License

MIT
