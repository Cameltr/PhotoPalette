# PhotoPalette Android

PhotoPalette v0.1 is a minimal Android prototype based on `photopalette_app_prd_v0.1_basic.md`.

## v0.1 Scope

The current app validates the smallest product loop:

```text
Pick one photo -> extract 5 colors and EXIF -> choose template/ratio -> edit title/signature -> export JPEG or PNG
```

Implemented:

1. Native Android single Activity app written in Kotlin.
2. System image picker for one local photo.
3. Three MVP templates: minimal white-border, magazine sidebar, and city palette.
4. Ratio switching: original, 4:5, 3:4, 1:1, and 9:16.
5. Photos are fitted into the template photo area without cropping.
6. Automatic 5-color extraction with fallback palette.
7. Automatic EXIF extraction for location, shooting date, camera, lens, focal length, aperture, shutter, and ISO when available.
8. Title and signature editing.
9. EXIF and HEX display toggles.
10. JPEG or PNG export to the system album.
11. Local reuse of signature, template, ratio, and display/export settings.
12. Refined poster templates and a neutral editorial UI style.
13. XML-based screen layout and drawable resources for easier UI iteration.

## Project Structure

Key implementation files:

1. `app/src/main/res/layout/activity_main.xml` defines the home, loading, and editor screens.
2. `app/src/main/res/drawable/` contains button, input, metadata, and background styles.
3. `app/src/main/java/com/photopalette/app/MainActivity.kt` binds XML views and coordinates user flow.
4. `app/src/main/java/com/photopalette/app/PaletteCardView.kt` renders the exportable poster canvas.
5. `app/src/main/java/com/photopalette/app/PaletteExtractor.kt` extracts the five-color palette.
6. `app/src/main/java/com/photopalette/app/ExifMetadataReader.kt` reads EXIF metadata.

## Design Notes

The editor uses a restrained paper-and-ink visual system so the photo and extracted colors stay dominant. The poster templates follow a few practical editorial rules:

1. Keep the photo as the main visual signal.
2. Preserve enough white or dark space for hierarchy.
3. Use limited high-contrast typography.
4. Keep display controls separate from export controls.
5. Wrap EXIF metadata instead of forcing long camera/lens strings into one line.

Not implemented in v0.1:

1. Manual metadata editing.
2. Manual color replacement and color sorting controls.
3. Template gallery page and bottom navigation.
4. Login, cloud sync, marketplace, or paid features.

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
