# Reader App — Milestone 1 (TXT only)

A hobby Android e-reader combining ReadEra's clean UX with Moon+ Reader's
customization depth. This milestone implements the full pipeline —
**scan → list → open → render → save progress** — for `.txt` files only,
so the architecture is proven before tackling EPUB/PDF complexity.

## What's here

- **data/local** — Room database (`Book`, `ReadingProgress` entities + DAOs)
- **data/parser** — `BookParser` interface + `TxtParser` implementation.
  This is the swap-point for future formats: add `EpubParser`, `PdfParser`,
  etc. as new classes implementing `BookParser`, register them in
  `MainActivity`'s `parsers` list, and nothing else needs to change.
- **data/repository** — `LibraryRepository` (folder scanning via Storage
  Access Framework) and `ProgressRepository`
- **domain/model** — `ParsedBook`/`Chapter`, the format-agnostic shape every
  parser converts into
- **ui/library** — book list screen with a folder picker (SAF)
- **ui/reader** — scrolling text reader with basic progress tracking
- **MainActivity** — manual wiring (no DI framework yet — intentional,
  so the full flow is easy to trace while the project is small)

## Building

This is now a complete, standalone Gradle project (root `settings.gradle.kts`,
root `build.gradle.kts`, Gradle wrapper included) — no Android Studio wizard
step needed first.

1. Open this folder in Android Studio (Koala or newer recommended), or run
   from the command line: `./gradlew assembleDebug`
2. Requires JDK 17+, Android SDK platform 34 and build-tools 34.0.0
   (Android Studio installs these automatically; via command line use
   `sdkmanager "platforms;android-34" "build-tools;34.0.0"`).
3. Run on a device/emulator (minSdk 26+). Tap **+** on the library screen,
   pick a folder containing `.txt` files, and they'll appear in the list.

A GitHub Actions workflow (`.github/workflows/android-build.yml`) builds
the debug APK on every push, since Android SDK downloads aren't reachable
from this project's cloud dev sessions — check the Actions tab for build
status instead of relying on a local machine.

## Next milestones (in suggested order)

1. **EPUB support** — add `EpubParser`, parsing manually via zip + XML
   (no third-party EPUB library); split chapters properly (TXT currently
   treats the whole file as one chapter)
2. **Reader settings** — font size/family, theme (light/dark/sepia),
   line spacing — surfaced via a bottom sheet from `ReaderScreen`
3. **Pagination** — replace scroll-based progress with real page boundaries
   (measuring actual text layout) so progress % is accurate and matches how
   Moon+/ReadEra report position; swap the scrolling reader for a swipeable
   `HorizontalPager`
4. **PDF support** — start with `PdfRenderer` for read-only viewing before
   attempting reflow
5. **TTS** — Android's built-in `TextToSpeech` API, straightforward to wire
   into `ReaderViewModel`
6. **Cloud sync** — Drive/Dropbox for reading progress across devices

## Known simplifications (by design, for this milestone)

- Progress tracking uses scroll-position ratio, not real pagination
- No DI framework — dependencies are constructed by hand in `MainActivity`
- No cover image extraction yet (`Book.coverPath` is unused for TXT)
- Single activity, no navigation library — screen switching is a simple
  `remember { mutableStateOf(...) }` in `MainActivity`
