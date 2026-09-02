# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A hobby Android e-reader (Kotlin + Jetpack Compose) combining ReadEra's UX with Moon+ Reader's customization depth. Single-module app (`app/`), manual dependency wiring (no Hilt/Koin), single Activity with no navigation library. See `README.md` for the feature milestone history and the "Known simplifications" list — those are deliberate, not gaps to silently "fix".

## Build / verify

```
./gradlew assembleDebug
```

**This will not work in a Claude Code cloud/web session.** Those sessions' network policy blocks `dl.google.com`, which is both the Android SDK's only distribution source and the host that Gradle's `google()` repository redirects to for every AndroidX/Compose artifact. `assembleDebug` fails immediately at plugin/dependency resolution before touching any app code. A GitHub Actions workflow (`.github/workflows/android-build.yml`) builds `assembleDebug` and uploads the debug APK as an artifact on every push — that is the real compile check; do not report a change as "working" without it actually passing there (or being run locally by the user, e.g. Android Studio).

No test source sets exist yet (`app/src/test`, `app/src/androidTest`) — there is no `./gradlew test` to run. For logic worth verifying before it reaches CI, this repo's established workaround is: extract the Android-independent part into its own file/object using only `java.*`/`javax.*` APIs (no `android.*`, no Compose), then validate it in a throwaway plain-JVM Kotlin Gradle project (`kotlin("jvm")` + `application` plugin, `mavenCentral()`/`gradlePluginPortal()` only — both reachable even when `dl.google.com` isn't) before copying the validated file into `app/`. `EpubDocumentParser` and `LinePaginator` (see below) were both built this way; follow the same split for new format parsers or measurement/layout logic rather than writing it Compose-first.

## Architecture

Layering is `ui/*Screen` + `ui/*ViewModel` → `data/repository/*` → `data/local/*` (Room) and `data/parser/*`, with `domain/model/*` as the shared vocabulary. All dependencies (the `AppDatabase`, repositories, parser list) are constructed by hand in `MainActivity.onCreate` and passed down — there is no DI container, so tracing "what depends on what" means reading `MainActivity.kt`, not annotations.

**Domain models are framework-agnostic on purpose.** `ParsedBook`/`Chapter` (`domain/model/ParsedBook.kt`) and `ReadingSettings`/`ReaderTheme`/`FontFamilyOption` (`domain/model/ReadingSettings.kt`) contain no Android or Compose types. Mapping `ReaderTheme` → Compose `Color` or `FontFamilyOption` → Compose `FontFamily` happens in the `ui/reader` layer (private extension functions in `ReaderScreen.kt`), not in the domain layer. Keep new domain types this way — it's what makes them testable outside Android per the pattern above.

**Format parsers: thin Android wrapper + pure Kotlin core.** `BookParser` (`data/parser/BookParser.kt`) is the interface every format implements; `LibraryRepository.scanFolder` and `MainActivity`'s `parsers` list are the two places a new format needs registering (extension in the former, `BookParser` instance in the latter — nothing else changes). `EpubParser` (Android: reads the `content://` URI via `ContentResolver`) delegates to `EpubDocumentParser` (`data/parser/epub/`, pure `java.util.zip` + `javax.xml.parsers`, no Android imports) for the actual OCF/OPF/XHTML parsing. Follow this split for any future format (PDF, FB2, ...) rather than writing the parser directly against `Context`/`Uri`.

**Pagination follows the same split.** `Paginator` (`ui/reader/Paginator.kt`) calls Compose's `TextMeasurer` to lay out each chapter's real text at the current font/size/width and converts the result into `LineMetrics`; `LinePaginator` (`ui/reader/pagination/LinePaginator.kt`, pure Kotlin) decides where lines get cut into pages and holds the whole-book progress-offset math (`globalOffset`/`totalLength`/`pageIndexForOffset` — converting between a single `ReadingProgress.characterOffset` and a `(chapterIndex, page)` pair). A chapter never spans a page boundary into the next chapter. `ReaderScreen` re-runs pagination in a `LaunchedEffect` on `Dispatchers.Default` whenever chapters, text style, or available size change — font/size/spacing changes in `ReaderSettingsSheet` trigger a full repagination, not just a re-render. `ReaderScreen` tracks the reader's *current* page position in local Compose state (updated on every swipe) separately from `ReaderUiState.characterOffset` (the value loaded once from `ReadingProgress` at book-open time) specifically so that a settings-triggered repagination restores the current position, not the session-start position.

**Reading pipeline**: `LibraryScreen` (SAF folder picker) → `LibraryRepository.scanFolder` (matches file extensions, inserts new `Book` rows) → tap a book → `ReaderViewModel.loadBook` picks the first `BookParser` where `canParse()` matches the file extension, parses into a `ParsedBook`, and loads any saved `ReadingProgress` → `Paginator`/`LinePaginator` turn it into pages → `HorizontalPager` renders them → page changes save progress back through `ProgressRepository`.

**Settings**: `SettingsRepository` (`data/repository/SettingsRepository.kt`) is SharedPreferences-backed but exposed as a `StateFlow<ReadingSettings>`, loaded once and updated in-memory + persisted together on every write — not a SharedPreferences change-listener `callbackFlow`, since there's exactly one writer (`ReaderSettingsSheet` via `ReaderViewModel`) and one long-lived repository instance.

## Gradle/versions

AGP 8.4.0, Kotlin 1.9.24, Compose compiler extension 1.5.14, KSP 1.9.24-1.0.20, Gradle wrapper pinned to 8.6 (AGP 8.4.0's minimum). `compileSdk`/`targetSdk` 34, `minSdk` 26. Room uses KSP (not kapt) for its annotation processor. Change these only if there's a real conflict — the user has asked to be told why, not just have them bumped.
