# PhotoPalette Android

PhotoPalette v0.1 is a minimal Android prototype based on `photopalette_app_prd_v0.1_basic.md`.

## v0.1 Scope

The current app validates the smallest product loop:

```text
Pick one photo -> extract 5 colors -> preview a palette card matching the photo aspect ratio -> edit title/signature -> export JPEG
```

Implemented:

1. Native Android single Activity app.
2. System image picker for one local photo.
3. Minimal white-border palette card that preserves the original photo aspect ratio without cropping.
4. Automatic 5-color extraction with fallback palette.
5. Automatic EXIF extraction for location, shooting date, and camera model when available.
6. Title and signature editing.
7. JPEG export to the system album.

Not implemented in v0.1:

1. Multiple templates.
2. Manual export ratio switching.
3. Full EXIF parameter display.
4. Manual metadata editing.
5. Login, cloud sync, marketplace, or paid features.

## Build

Create `local.properties` with your Android SDK path:

```properties
sdk.dir=/Users/yourname/Library/Android/sdk
```

Then build:

```bash
./gradlew :app:assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Documents

1. Full original PRD: `photopalette_app_prd_mvp.md`
2. v0.1 basic PRD: `photopalette_app_prd_v0.1_basic.md`
3. Development breakdown and estimates: `docs/requirements_breakdown_estimate.md`
