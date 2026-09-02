# Reader App — Milestone 4 (TXT + EPUB, reader settings, pagination)

A hobby Android e-reader combining ReadEra's clean UX with Moon+ Reader's
customization depth. This milestone implements the full pipeline —
**scan → list → open → render → save progress** — for `.txt` and `.epub`
files, with a font/size/spacing/theme picker and real swipeable pagination,
before tackling PDF.

## What's here

- **data/local** — Room database (`Book`, `ReadingProgress` entities + DAOs)
- **data/parser** — `BookParser` interface, `TxtParser`, and `EpubParser`.
  `EpubParser` is a thin Android wrapper (reads the `content://` URI into
  bytes) around `data/parser/epub/EpubDocumentParser`, which does the actual
  zip + XML parsing (OCF `container.xml` → OPF manifest/spine → XHTML
  chapters) with no third-party EPUB library and no Android dependencies —
  that separation is what let it be unit-tested against synthetic EPUB
  fixtures outside of a full Android build. `BookParser` is the swap-point
  for future formats: add `PdfParser` etc. as a new class implementing it,
  register it in `MainActivity`'s `parsers` list, and nothing else needs to
  change.
- **data/repository** — `LibraryRepository` (folder scanning via Storage
  Access Framework), `ProgressRepository`, and `SettingsRepository` (thin
  SharedPreferences wrapper exposing reading settings as a
  `StateFlow<ReadingSettings>`)
- **domain/model** — `ParsedBook`/`Chapter` (format-agnostic parsed content)
  and `ReadingSettings`/`ReaderTheme`/`FontFamilyOption` (reader preferences;
  framework-agnostic on purpose — mapping to actual Compose `Color`/
  `FontFamily` values lives in the ui layer)
- **ui/library** — book list screen with a folder picker (SAF)
- **ui/reader** — paginated, swipeable reader (`HorizontalPager`), font/
  size/spacing/theme applied live; **ui/reader/components/ReaderSettingsSheet**
  is the bottom sheet (opened from the "Aa" button in the top bar) that edits
  those settings. **`Paginator`** measures the real, current-font/size text
  layout via Compose's `TextMeasurer` to find actual page breaks (one chapter
  never spans a page boundary into another), then hands the per-line
  measurements to **`ui/reader/pagination/LinePaginator`**, which is pure
  Kotlin (no Android dependency) and does the actual "which lines fit on this
  page" + book-wide progress-offset math — same split as `EpubParser`/
  `EpubDocumentParser`, and unit-tested the same way.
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
   pick a folder containing `.txt`/`.epub` files, and they'll appear in the
   list.

A GitHub Actions workflow (`.github/workflows/android-build.yml`) builds
the debug APK on every push, since Android SDK downloads aren't reachable
from this project's cloud dev sessions — check the Actions tab for build
status instead of relying on a local machine.

## Next milestones (in suggested order)

1. **PDF support** — start with `PdfRenderer` for read-only viewing before
   attempting reflow
2. **TTS** — Android's built-in `TextToSpeech` API, straightforward to wire
   into `ReaderViewModel`
3. **Cloud sync** — Drive/Dropbox for reading progress across devices

## Known simplifications (by design, for this milestone)

- No DI framework — dependencies are constructed by hand in `MainActivity`
- No cover image extraction yet (`Book.coverPath` is unused)
- Single activity, no navigation library — screen switching is a simple
  `remember { mutableStateOf(...) }` in `MainActivity`
- `EpubDocumentParser` buffers the whole EPUB into memory (simplest approach
  for a `content://` stream, which isn't seekable) — fine for typical
  novel-sized EPUBs, would need revisiting for huge illustrated ones
- No EPUB cover, TOC (nav/ncx), or DRM handling yet — reading order comes
  from the OPF spine only; chapter titles are best-effort (first `<h1-h3>`
  in each chapter file, or `null`)
- Pagination re-measures a whole chapter on every settings change (a slider
  drag can trigger several re-measures in quick succession); fine for
  typical chapter/novel sizes on Dispatchers.Default, could debounce later
  if it's ever noticeable on a real device
- A chapter never spans across a page boundary into the next chapter — the
  next chapter always starts on a fresh page, even if the previous one ended
  with lots of blank space
