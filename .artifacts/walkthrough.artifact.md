# Walkthrough - Architecture Refactoring, SM-2 Spaced Repetition & App Icon

## Changes Made

### Architecture & Activity Refactoring
- **`DeckListActivity` (`DeckListActivity.kt`)**: Refactored and renamed from `MainActivity` to act exclusively as the **Deck List** screen. Handles folder selection via Storage Access Framework, persisting folder URI, deck creation, deck deletion, launching `StudyCardActivity`, and displaying due card counts alongside total cards in `(dueCards/totalCards)` format (e.g. `(3/15)`).
  - **ActionBar Menu & Reload Action**: Inflates `menu_deck_list.xml` in `onCreateOptionsMenu` providing a "Reload" ActionBar menu item (`R.id.action_reload`) featuring the refresh vector icon (`@drawable/ic_refresh`, configured with `app:showAsAction="always"`). Selecting Reload in `onOptionsItemSelected` calls `refreshDeckList()` to re-read files from the folder and update the list of available decks and due card counts.
- **`StudyCardActivity` (`StudyCardActivity.kt`)**: Dedicated activity handling **Study Mode** for a specific deck. Features interactive flashcard study session incorporating SM-2 spaced repetition, card flip functionality (front/back), navigation controls, SM-2 quality rating buttons (Again, Hard, Good, Easy), and **due-date-based card filtering** (`dueCardIndices` filtering cards where `prog.dueDate <= currentTime`, with appropriate empty state messaging when no cards are due). Automatically reloads deck data and updates due cards in `onResume()` when returning from editing.
  - **ActionBar Menu & Navigation**: Configured standard Up/Back button navigation (`android.R.id.home`) enabled via `supportActionBar?.setDisplayHomeAsUpEnabled(true)` to return to `DeckListActivity`. Inflates `menu_study_card.xml` providing an ActionBar menu with an "Edit Deck" menu item (`R.id.action_edit_deck`) featuring the edit vector icon (`@drawable/ic_edit`, configured with `app:showAsAction="ifRoom"`) to launch `EditCardActivity`.
  - **Card Shuffling**: Randomizes the order of due cards upon loading deck data (`dueCardIndices.shuffle()`) so flashcards are presented in a random order during study sessions. Re-queued "Again" cards are also shuffled (`againCardIndices.shuffled()`) before starting each subsequent review cycle.
  - **Again Card Re-Queue Session Flow**: Implemented dynamic re-queueing for cards rated "Again" (`quality < 3`). Cards rated "Again" are tracked in `againCardIndices` during the study session and, once the initial due card review list (`dueCardIndices`) is exhausted, are automatically re-queued into `dueCardIndices` for subsequent review within the same session until all missed cards are addressed.
- **`EditCardActivity` (`EditCardActivity.kt`)**: Extracted from `StudyCardActivity` into a dedicated activity handling **Card Editor Mode**. Provides comprehensive card management allowing users to view, add, edit, and delete cards within the deck, persisting changes immediately to the deck file and updating associated progress entries.
  - **ActionBar Navigation**: Implemented standard Up/Back button navigation (`android.R.id.home`) enabled via `supportActionBar?.setDisplayHomeAsUpEnabled(true)` to finish the activity and return to `StudyCardActivity`.
- **Layouts & Menus**: Organized into clean layout and menu files:
  - `activity_deck_list.xml` for deck listing/folder selection.
  - `activity_study_card.xml` and `menu_study_card.xml` for study sessions and ActionBar action item with edit icon (`@drawable/ic_edit`).
  - `activity_edit_card.xml`, `item_card_editor.xml`, and `dialog_edit_card.xml` for card editing and management.

### Adaptive App Icon (Ring-Bound Flashcard Notebook)
- **Background Layer (`ic_launcher_background.xml`)**: Designed a modern vector background featuring a linear gradient transitioning from Deep Indigo (`#0F172A`) to Vibrant Blue (`#3B82F6`), layered with a radial light glow center and subtle geometric grid lines creating a notebook grid pattern.
- **Foreground Layer (`ic_launcher_foreground.xml`)**: Created an adaptive vector foreground depicting a 3D ring-bound flashcard notebook motif:
  - **Stacked Flashcards**: Three layered cards with realistic rotation offsets (Bottom card at +6°, Middle card at -4°, Top card straight at 0°) and soft drop shadows for depth.
  - **Top Card Detail**: Clean white surface with a vibrant blue header accent stripe (`#2563EB`), punched hole with a metallic grommet ring (`#94A3B8`), stylized Hiragana character 「あ」 (`#1E3A8A`), vocabulary category pill badge, and ruled blue notebook lines (`#3B82F6` / `#93C5FD` / `#CBD5E1`).
  - **3D Binder Ring Structure**: Dual-pass binder ring rendering with back half arc behind the cards and front metallic silver ring with specular highlights and drop shadow overlaying the top card for authentic ring-bound depth.

### Core Algorithms & Data Models
- **`CardProgress` (`CardProgress.kt`)**: Added data model tracking repetitions (`reps`), interval in days (`interval`), easiness factor (`easeFactor`, default 2.5), and due date timestamp (`dueDate`). Includes serialization and line parsing logic.
- **`Sm2Algorithm` (`Sm2Algorithm.kt`)**: Implemented the SuperMemo 2 (SM-2) spaced repetition scheduling algorithm. Computes updated easiness factor, repetition count, interval length, and next due date based on user review rating (0 to 5 quality scale).
- **`ProgressManager` (`ProgressManager.kt`)**: Implemented management for `_progress.txt` persistence files alongside deck files (e.g., `deck.txt` -> `deck_progress.txt`). Handles loading, saving, serialization, parsing, and padding/trimming progress lists to match the current card count.
  - **SAF `parentFile` Nullability Fix**: Fixed `ProgressManager.loadProgress` by accepting `parentDir: DocumentFile` explicitly rather than relying on `deckFile.parentFile`, which can be null in certain Storage Access Framework (SAF) URI provider implementations.

### Automated Tests
- **`Sm2AlgorithmTest` (`Sm2AlgorithmTest.kt`)**: Comprehensive unit tests covering initial review ratings, subsequent review intervals, "Again" rating resets, and easiness factor minimum bounds (>= 1.3).
- **`ProgressManagerTest` (`ProgressManagerTest.kt`)**: Unit tests validating progress filename generation (`_progress.txt`), serialization/parsing roundtrips, and handling of progress lines.

## What Was Tested
- Executed unit tests (`Sm2AlgorithmTest` and `ProgressManagerTest`) to verify correctness of the SM-2 calculations and `_progress.txt` persistence handling.
- Built and tested the app using gradle (`:app:assembleDebug` and `:app:testDebugUnitTest`) to ensure clean compilation and successful test execution across `DeckListActivity`, `StudyCardActivity`, and `EditCardActivity`.
- Verified vector drawables (`ic_launcher_background.xml` & `ic_launcher_foreground.xml`) compile without XML errors and correctly define adaptive icon background/foreground layers.

## Validation Results
- All unit tests pass successfully.
- Gradle build succeeds without issues.
- Adaptive launcher icons validate with proper viewport sizing (108dp x 108dp), gradient elements, vector paths, and layer separation.
