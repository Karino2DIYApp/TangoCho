# Walkthrough - Architecture Refactoring, SM-2 Spaced Repetition, App Icon, Japanese Localization & Debug Build Configuration

## Changes Made

### Architecture & Activity Refactoring
- **`DeckListActivity` (`DeckListActivity.kt`)**: Refactored and renamed from `MainActivity` to act exclusively as the **Deck List** screen. Handles folder selection via Storage Access Framework, persisting folder URI, deck creation, deck deletion, launching `StudyCardActivity`, and displaying due card counts alongside total cards in `(dueCards/totalCards)` format (e.g. `(3/15)`).
  - **ActionBar Menu & Reload Action**: Inflates `menu_deck_list.xml` in `onCreateOptionsMenu` providing a "Reload" ActionBar menu item (`R.id.action_reload`) featuring the refresh vector icon (`@drawable/ic_refresh`, configured with `app:showAsAction="always"`). Selecting Reload in `onOptionsItemSelected` calls `refreshDeckList()` to re-read files from the folder and update the list of available decks and due card counts.
- **`StudyCardActivity` (`StudyCardActivity.kt`)**: Dedicated activity handling **Study Mode** for a specific deck. Features interactive flashcard study session incorporating SM-2 spaced repetition, card flip functionality (front/back), navigation controls, SM-2 quality rating buttons (Again, Hard, Good, Easy), and **due-date-based card filtering** (`dueCardIndices` filtering cards where `prog.dueDate <= currentTime`, with appropriate empty state messaging when no cards are due). Automatically reloads deck data and updates due cards in `onResume()` when returning from editing.
  - **ActionBar Menu & Navigation**: Configured standard Up/Back button navigation (`android.R.id.home`) enabled via `supportActionBar?.setDisplayHomeAsUpEnabled(true)` to return to `DeckListActivity`. Inflates `menu_study_card.xml` providing an ActionBar menu with an "Edit Deck" menu item (`R.id.action_edit_deck`) featuring the edit vector icon (`@drawable/ic_edit`, configured with `app:showAsAction="ifRoom"`) to launch `EditCardActivity`.
  - **Card Shuffling**: Randomizes the order of due cards upon loading deck data (`dueCardIndices.shuffle()`) so flashcards are presented in a random order during study sessions. Re-queued "Again" cards are also shuffled (`againCardIndices.shuffled()`) before starting each subsequent review cycle.
  - **Again Card Re-Queue Session Flow & Due Date Adjustment**: Implemented dynamic re-queueing for cards rated "Again" (`quality < 3`). Cards rated "Again" are tracked in `againCardIndices` during the study session and, once the initial due card review list (`dueCardIndices`) is exhausted, are automatically re-queued into `dueCardIndices` for subsequent review within the same session until all missed cards are addressed. Additionally, for "Again" ratings, `dueDate` is explicitly set to `currentTimeMillis` (current timestamp), enabling immediate retry and availability upon return or activity recreation.
  - **Optimized Deferred Progress Saving & Session Completion Persistence (`isProgressDirty`, `onStop`, & Session Completion)**: Implemented efficient deferred progress persistence. Instead of writing to disk on every single flashcard rating, reviews mark an `isProgressDirty` flag. Progress changes are persisted to storage in `onStop()` when `isProgressDirty` is true, and are also **immediately saved upon deck study session completion** (when all due cards and re-queued "Again" cards are finished, showing the completion toast and saving progress). This minimizes I/O overhead during study sessions while ensuring progress is securely persisted upon session completion.
- **`EditCardActivity` (`EditCardActivity.kt`)**: Extracted from `StudyCardActivity` into a dedicated activity handling **Card Editor Mode**. Provides comprehensive card management allowing users to view, add, edit, and delete cards within the deck, persisting changes immediately to the deck file and updating associated progress entries.
  - **ActionBar Navigation**: Implemented standard Up/Back button navigation (`android.R.id.home`) enabled via `supportActionBar?.setDisplayHomeAsUpEnabled(true)` to finish the activity and return to `StudyCardActivity`.
- **Layouts & Menus**: Organized into clean layout and menu files:
  - `activity_deck_list.xml` for deck listing/folder selection.
  - **`item_deck_file.xml` Refactoring (Two-Row Vertical Layout)**: Refactored the deck list item layout from a single horizontal row into a clean two-row vertical `LinearLayout`:
    - **Top Row**: Full-width deck name (`tv_deck_name`) with bold text, single-line display, and ellipsis truncation (`ellipsize="end"`), preventing deck names from being squeezed out or truncated by stats text and action buttons on narrow mobile screens.
    - **Bottom Row**: Horizontal layout containing deck due/total statistics (`tv_deck_stats`), a spacer view (`layout_weight="1"`), and Edit (`btn_edit_deck`) and Delete (`btn_delete_deck`) action buttons.
  - `activity_study_card.xml` and `menu_study_card.xml` for study sessions and ActionBar action item with edit icon (`@drawable/ic_edit`).
  - `activity_edit_card.xml`, `item_card_editor.xml`, and `dialog_edit_card.xml` for card editing and management.

### Japanese Localization (`res/values-ja/strings.xml`)
- **`res/values-ja/strings.xml`**: Added complete Japanese string resources localized for all UI elements, actions, menu options, dialogs, rating buttons (`もう一度`, `難しい`, `良い`, `簡単`), and empty/error states.
- **App Name (`app_name`)**: Set the localized app name to **「単語帳」** for Japanese locale users, ensuring native user experience.

### Adaptive App Icon (Ring-Bound Flashcard Notebook)
- **Background Layer (`ic_launcher_background.xml`)**: Designed a modern vector background featuring a linear gradient transitioning from Deep Indigo (`#0F172A`) to Vibrant Blue (`#3B82F6`), layered with a radial light glow center and subtle geometric grid lines creating a notebook grid pattern.
- **Foreground Layer (`ic_launcher_foreground.xml`)**: Created an adaptive vector foreground depicting a 3D ring-bound flashcard notebook motif:
  - **Stacked Flashcards**: Three layered cards with realistic rotation offsets (Bottom card at +6°, Middle card at -4°, Top card straight at 0°) and soft drop shadows for depth.
  - **Top Card Detail**: Clean white surface with a vibrant blue header accent stripe (`#2563EB`), punched hole with a metallic grommet ring (`#94A3B8`), stylized Hiragana character 「あ」 (`#1E3A8A`), vocabulary category pill badge, and ruled blue notebook lines (`#3B82F6` / `#93C5FD` / `#CBD5E1`).
  - **3D Binder Ring Structure**: Dual-pass binder ring rendering with back half arc behind the cards and front metallic silver ring with specular highlights and drop shadow overlaying the top card for authentic ring-bound depth.

### Core Algorithms & Data Models
- **`DeckLine` Representation (`DeckLine.kt`)**: Introduced a sealed class hierarchy (`DeckLine.Card`, `DeckLine.Comment`, `DeckLine.Blank`) representing different line types within deck `.txt` files.
- **`CardParser` (`CardParser.kt`) & `CardSerializer` (`CardSerializer.kt`)**: Implemented robust deck file parsing and serialization via `parseDeckLines` and `serializeDeckLines`.
  - **Comment (`#`) & Blank Line Preservation**: Unlike traditional parsers that strip comments and formatting, `CardParser` parses deck files into structured `DeckLine` items, and `CardSerializer` serializes `DeckLine` sequences back to disk. When users add, edit, or delete cards in `EditCardActivity`, user-defined comments (`#`) and blank lines within the deck `.txt` file are fully preserved during round-trip persistence, preventing custom notes and file structure from being lost.
  - **Fallback/Legacy Support**: Backward compatibility is maintained for parsing raw lists of cards (`parseCards`, `parseLine`), where blank lines and comments (`#` with optional leading whitespace) are automatically filtered out.
- **`CardProgress` (`CardProgress.kt`)**: Added data model tracking repetitions (`reps`), interval in days (`interval`), easiness factor (`easeFactor`, default 2.5), and due date timestamp (`dueDate`). Includes serialization and line parsing logic.
- **`Sm2Algorithm` (`Sm2Algorithm.kt`)**: Implemented the SuperMemo 2 (SM-2) spaced repetition scheduling algorithm with robust Learning Phase steps and interval type handling:
  - **Learning Phase Steps**:
    - **Step 0 (`reps = 0`)**: Initial successful review (`quality >= 3`) schedules the next review in **30 minutes** (`30L * 60L * 1000L`).
    - **Step 1 (`reps = 1`)**: Second successful review schedules the next review in **2 hours** (`2L * 60L * 60L * 1000L`).
    - **Step 2 (`reps = 2`)**: Third successful review schedules the next review in **2 days** (`2L * 24L * 60L * 60L * 1000L`).
  - **Mature Phase & Exponential Intervals (`reps >= 3`)**: Subsequent reviews scale exponentially by multiplying the previous interval by the updated easiness factor (`newEf`), with a minimum bound of 1 day (`24L * 60L * 60L * 1000L`).
  - **"Again" Rating Reset & Due Date (`quality < 3`)**: Any review rated "Again" resets repetition count to `0`, interval to **30 minutes**, and sets `dueDate = currentTimeMillis` for immediate retry/availability upon return or activity recreation, while decreasing the easiness factor (`efDelta` reduction with a minimum easiness floor of `1.3`).
  - **Interval Type & Precision**: All interval values are stored and calculated in milliseconds (`Long`), ensuring precise scheduling across both short-term learning steps and long-term mature intervals.
- **`ProgressManager` (`ProgressManager.kt`)**: Implemented management for `_progress.txt` persistence files alongside deck files (e.g., `deck.txt` -> `deck_progress.txt`). Handles loading, saving, serialization, parsing, and padding/trimming progress lists to match the current card count.
  - **SAF `parentFile` Nullability Fix**: Fixed `ProgressManager.loadProgress` by accepting `parentDir: DocumentFile` explicitly rather than relying on `deckFile.parentFile`, which can be null in certain Storage Access Framework (SAF) URI provider implementations.

### Build Configuration & Debug Variant (`app/build.gradle.kts`)
- **Debug Build Type**: Configured the `debug` build variant in `app/build.gradle.kts` with:
  - `applicationIdSuffix = ".debug"`: Appends `.debug` to the application ID for debug builds, allowing side-by-side installation with release/production builds.
  - `resValue("string", "app_name", "単語帳 (Debug)")`: Customizes the app name for debug builds to **「単語帳 (Debug)」** for easy visual identification on device home screens and task switchers.

### Documentation (`README.md`)
- **`README.md` (`README.md`)**: Created to document the field structure and definitions used in `_progress.txt` files for tracking flashcard learning progress:
  - `reps`: 学習回数（レペティション / ラーニングフェーズのステップ段階）
  - `interval`: 間隔（ミリ秒単位）
  - `easeFactor`: 容易度ファクター (Easiness Factor, EF)
  - `dueDate`: 次回復習期日のタイムスタンプ（エポックミリ秒）

### Automated Tests
- **`CardParserTest` (`CardParserTest.kt`)**: Unit tests validating tab-delimited card parsing, comment line handling (`#`), empty line filtering, and multi-tab line handling.
- **`CardSerializerTest` (`CardSerializerTest.kt`)**: Unit tests validating serialization of cards and `DeckLine` entities, stream serialization, and round-trip preservation of comments (`#`) and blank lines.
- **`Sm2AlgorithmTest` (`Sm2AlgorithmTest.kt`)**: Comprehensive unit tests covering initial review ratings, subsequent review intervals, "Again" rating resets, and easiness factor minimum bounds (>= 1.3).
- **`ProgressManagerTest` (`ProgressManagerTest.kt`)**: Unit tests validating progress filename generation (`_progress.txt`), serialization/parsing roundtrips, and handling of progress lines.

## What Was Tested
- Executed unit tests (`CardParserTest`, `CardSerializerTest`, `Sm2AlgorithmTest`, and `ProgressManagerTest`) to verify correctness of card parsing, `DeckLine` representation, comment (`#`) & blank line preservation during round-trips, SM-2 calculations, and `_progress.txt` persistence handling.
- Built and tested the app using gradle (`:app:assembleDebug` and `:app:testDebugUnitTest`) to ensure clean compilation and successful test execution across `DeckListActivity`, `StudyCardActivity` (including deferred progress saving via `isProgressDirty`, `onStop`, and immediate session completion persistence), and `EditCardActivity` (preserving comments and blank lines during card editing).
- Verified vector drawables (`ic_launcher_background.xml` & `ic_launcher_foreground.xml`) compile without XML errors and correctly define adaptive icon background/foreground layers.
- Verified Japanese localization string resources (`res/values-ja/strings.xml`) and app name **「単語帳」** configuration.
- Verified debug build variant configuration (`applicationIdSuffix = ".debug"` and `resValue("string", "app_name", "単語帳 (Debug)")`).

## Validation Results
- All unit tests pass successfully, including `CardParserTest`, `CardSerializerTest`, `Sm2AlgorithmTest`, and `ProgressManagerTest`.
- Deck `.txt` file comment line support (`#`), blank line filtering/preservation via `DeckLine`, and `EditCardActivity` round-trip deck file updates verified and tested successfully.
- Gradle build succeeds without issues, and study progress is efficiently batched and persisted via `isProgressDirty` flag, `onStop()` hook, and session completion handler in `StudyCardActivity`.
- Adaptive launcher icons validate with proper viewport sizing (108dp x 108dp), gradient elements, vector paths, and layer separation.
- Japanese localization strings compile successfully and correctly support locale-based UI rendering.
- Debug build variant configuration successfully applies package suffix `.debug` and app name **「単語帳 (Debug)」**.
