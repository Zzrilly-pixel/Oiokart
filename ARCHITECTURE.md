# Oiokart architecture

## Shape of the app

```
MainActivity -> OiokartTheme -> OiokartApp
                                  |-- SplashScreen (2s, then crossfade)
                                  |-- StudioScreen(StudioState)         drawing UI
                                  |-- OnboardingDialog                  only while no profile exists
                                  |-- ProfileDialog                     view / edit / erase
                                  |-- ToastHost                         short messages
```

`OiokartApp` owns everything that touches the outside world: the photo picker, the project file pickers, the
profile store and background work. The studio only receives a `StudioActions` object, so it stays free of Android APIs.

## The page model

A drawing is a list of `Layer`s: `Ink` (a stroke or shape) and `PhotoLayer`. Positions are in **page units**, where the
long side of every page format is 1000. The screen draws the page with one uniform scale and offset (`PageFit`).

This is why rotation works: nothing about a drawing depends on the screen size, so the same strokes redraw
correctly in portrait, landscape or a resized window. `configChanges` keeps the activity alive on rotation, so the
canvas and any open dialog survive without a reload.

Rendering is two stacked canvases: paper, photos and guides underneath, ink above in an offscreen layer. The eraser
uses `BlendMode.Clear` on the ink layer only, so it never removes paper or photos. Export repeats the same order
(paper, photos, ink) into an `ImageBitmap` at 2x.

## ADR-1: The profile is local, not an account

**Status:** accepted

**Context.** The brief asks for a profile with name, email and password, and says the user should not have to sign in.

**Decision.** Store the profile in the app's private `SharedPreferences`. Keep the password only as a salted
PBKDF2-HMAC-SHA256 hash (120,000 iterations, 16-byte random salt, constant-time compare). The password gates
**editing** the profile. It does not gate opening the app.

**Consequences.**
- No server, no sign-in screen, works offline, nothing to leak from a backend.
- The email is not verified and not used for anything yet. It is there for a future opt-in sync or export.
- A forgotten password cannot be recovered. "Erase profile" removes it and starts setup again, and it needs no
  password on purpose, so nobody is locked out. That also means the password protects against accidental edits,
  not against someone holding the unlocked phone. If real protection is needed later, add a device-credential prompt.
- `allowBackup` is off so the hash never reaches cloud backups.

## ADR-2: Photos sit under ink

**Status:** accepted

**Decision.** Photos are always drawn beneath ink, whatever order they were added. The eraser works on ink only.

**Consequences.** Tracing and sketching over a photo works, and erasing never damages a photo. The cost is that you
cannot draw behind a photo. Per-layer ordering would need a layer list in the UI and is the natural next step.

## ADR-3: Project files are JSON

**Status:** accepted

**Decision.** `.oiokart` files are UTF-8 JSON: page format, paper, guide, and a list of layers. Strokes store flat
`[x, y, x, y ...]` arrays. Photos store their compressed bytes as Base64 (JPEG, or PNG if the image has transparency).

**Consequences.** Easy to read, version and repair, and no extra dependency. Files with photos are about a third
larger than the images themselves. Photos are capped at 1600 px on the long side when imported, which bounds file size and memory.

## Known limits

- Drawing is lost if Android kills the process while the app is in the background. There is no autosave yet.
- Long freehand strokes rebuild their smoothed path on every move, which can lag on very long strokes.
- Android 8 and 9 save exports to the app's own Pictures folder, because adding to the gallery there needs a storage permission. Use Share to move them.
- The first release is a debug build, signed with the debug key.

## Adding a tool

1. Add an entry to `Tool` in `Model.kt`.
2. Handle it in `drawInk` in `Render.kt` (it is used by both the screen and export).
3. Add a glyph in `tools/make_icons.py`, rerun it, and map the tool in `Tool.glyph` in `StudioScreen.kt`.
