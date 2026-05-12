# Minimal 5-Color Palette Card MVP

## Requirement Brief

### Goal

Deliver a focused MVP for PhotoPalette where a user selects one local photo, the app extracts five usable dominant colors, and the photo is rendered into one minimal 5-color palette card template that can be previewed and exported.

This MVP intentionally narrows the product to one template and stable local processing. It does not attempt advanced color aesthetics or manual crop editing in this phase.

### User Flow

1. User opens the app and taps "选择照片".
2. User selects one local image through the system picker.
3. App decodes the image locally, extracts five colors, reads available metadata, and opens the editor.
4. Editor shows the minimal palette card with HEX values visible by default.
5. User can edit title and signature.
6. User can tap a prominent "重新提取色票" action near the title/signature editing area.
7. User exports the current card to the system album.

### Functional Requirements

- Only one card template is in MVP: minimal 5-color palette card.
- The default and only active template is `minimal_palette`.
- The app extracts exactly five colors for every valid selected image.
- Extraction failure or invalid image input falls back to the existing neutral five-color fallback palette.
- Color extraction target is stable and usable output, not high-end aesthetic matching.
- HEX values are visible by default.
- Fixed-ratio card rendering may use center-crop to preserve layout stability.
- The "重新提取色票" action is a prominent editor action, placed near title/signature controls rather than buried in secondary display options.
- Re-extraction uses the current loaded bitmap and updates the visible card palette immediately.
- Preview and export use the same rendering path so the exported card matches the editor preview.
- Photo processing remains local; the app must not upload source photos.

### Non-Goals

- Magazine and city templates are not part of this MVP.
- Manual color replacement is not part of this MVP.
- Manual palette sorting is not part of this MVP.
- Drag, pan, or pinch zoom crop editing is not part of this MVP.
- Advanced K-Means/LAB extraction quality is not required for this MVP.
- Multi-photo palette extraction is not part of this MVP.
- Cloud sync, accounts, marketplace, and paid features are not part of this MVP.

### Edge Cases

- If the user cancels image selection, the app keeps the current state.
- If the image cannot be decoded, the app shows a readable failure message.
- If extraction returns too few usable colors, the palette is padded with fallback colors.
- Transparent or nearly transparent pixels should not dominate extraction.
- Very bright, very dark, and nearly single-color photos must still produce five visible swatches.
- Repeated taps on "重新提取色票" must not crash or corrupt the current editor state.
- Exported output must reflect the current palette after re-extraction.

### Acceptance Criteria

- Selecting a photo opens the editor with one minimal palette card template.
- The template shows exactly five swatches.
- HEX values are shown by default on first launch and after fresh install.
- The app no longer presents magazine or city template choices in the MVP UI.
- Tapping "重新提取色票" recalculates and refreshes the five swatches for the current photo.
- Re-extraction does not change title, signature, ratio, or export format.
- Fixed-ratio output remains visually stable using center-crop.
- Exported JPEG/PNG includes the same photo crop, five swatches, HEX visibility state, title, and signature shown in preview.
- Photo processing is local-only.

## Technical Review

### Verdict

Approve with changes.

The scope is compatible with the current single-Activity, custom-View architecture. The requirement is now narrow enough to implement without new dependencies or a large refactor.

### Key Risks

- The existing app already contains three template paths. Hiding two templates is low risk, but leaving dead template code may confuse future maintenance if not documented.
- HEX default changes persisted preference behavior. Existing users may retain their saved `showHex` value unless a deliberate preference migration is added.
- Re-extraction should run off the UI thread because extraction scans pixels.
- Center-crop is accepted for layout stability, but without manual crop editing some users may lose important photo content.
- Drag/pinch crop editing is deferred because it would require gesture state, crop transform persistence, and export-coordinate parity.

### Required Changes

- Remove or hide magazine and city template controls from the MVP UI.
- Force or default template selection to `minimal_palette`.
- Change first-run HEX default to visible.
- Add a prominent "重新提取色票" editor action near title/signature controls.
- Run re-extraction against `currentBitmap` off the UI thread and update `currentPalette` plus `PaletteCardView` on the UI thread.
- Add focused tests for `PaletteExtractor` if the project test setup supports local JVM tests.

### Test Expectations

- Unit test `PaletteExtractor.extract()` for fallback, five-color output, transparent input behavior, and stable sorting.
- Manual test normal photo, bright photo, dark photo, single-color photo, horizontal photo, vertical photo.
- Manual test re-extraction after editing title/signature to ensure text remains unchanged.
- Manual test export after re-extraction to confirm preview/export parity.

## Implementation Plan

### Files To Inspect

- `app/src/main/java/com/photopalette/app/MainActivity.kt`
- `app/src/main/java/com/photopalette/app/PaletteCardView.kt`
- `app/src/main/java/com/photopalette/app/PaletteExtractor.kt`
- `app/src/main/res/layout/activity_main.xml`
- `app/build.gradle`

### Files To Change

- `app/src/main/res/layout/activity_main.xml`
  - Add prominent "重新提取色票" button near title/signature inputs.
  - Hide or remove magazine/city template controls.
- `app/src/main/java/com/photopalette/app/MainActivity.kt`
  - Bind the re-extract button.
  - Recompute palette from `currentBitmap` off the UI thread.
  - Update `showHex` first-run default to true.
  - Keep template selection fixed to `minimal_palette` for MVP.
- `app/src/main/java/com/photopalette/app/PaletteCardView.kt`
  - No major change expected unless simplifying template access.
- `app/src/test/java/com/photopalette/app/PaletteExtractorTest.kt`
  - Add tests if JVM test dependencies are available or added.

### Approach

1. Preserve the existing minimal template rendering path.
2. Narrow template UI to a single visible minimal template experience.
3. Change HEX default from false to true for fresh installs.
4. Add `reExtractPalette()` in `MainActivity`.
5. In `reExtractPalette()`, guard against null or recycled bitmap, run extraction on a background thread, then update `currentPalette` and `cardView.setPalette()`.
6. Keep current title, signature, ratio, display toggles, and export format untouched during re-extraction.
7. Add or update focused tests around palette extraction behavior.
8. Build and manually verify the MVP loop.

### Verification

- `./gradlew :app:testDebugUnitTest`
- `./gradlew :app:assembleDebug`
- Manual editor verification:
  - Select photo.
  - Confirm only minimal template is exposed.
  - Confirm HEX is visible by default.
  - Tap "重新提取色票".
  - Confirm five swatches update and title/signature remain unchanged.
  - Export and compare output with preview.

### Deferred Follow-Up

Support user-controlled crop adjustment inside the photo region:

- Drag to reposition center-crop.
- Pinch to zoom.
- Persist crop transform per selected photo/session.
- Use the same transform in preview and export.
