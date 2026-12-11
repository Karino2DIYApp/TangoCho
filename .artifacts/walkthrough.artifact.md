# Walkthrough - Architecture Refactoring & SM-2 Spaced Repetition

## Changes Made

### Architecture & Activity Refactoring
- **`DeckListActivity` (`DeckListActivity.kt`)**: Refactored and renamed from `MainActivity` to act exclusively as the **Deck List** screen. Handles folder selection via Storage Access Framework, persisting folder URI, deck creation, deck deletion, launching `StudyCardActivity`, and displaying due card counts alongside total cards in `(dueCards/totalCards)` format (e.g. `(3/15)`).
- **`StudyCardActivity` (`StudyCardActivity.kt`)**: Dedicated activity handling **Study Mode** for a specific deck. Features interactive flashcard study session incorporating SM-2 spaced repetition, card flip functionality (front/back), navigation controls, SM-2 quality rating buttons (Again, Hard, Good, Easy), and **due-date-based card filtering** (`dueCardIndices` filtering cards where `prog.dueDate <= currentTime`, with appropriate empty state messaging when no cards are due). Automatically reloads deck data and updates due cards in `onResume()` when returning from editing.
  - **Card Shuffling**: Randomizes the order of due cards upon loading deck data (`dueCardIndices.shuffle()`) so flashcards are presented in a random order during study sessions. Re-queued "Again" cards are also shuffled (`againCardIndices.shuffled()`) before starting each subsequent review cycle.
  - **Again Card Re-Queue Session Flow**: Implemented dynamic re-queueing for cards rated "Again" (`quality < 3`). Cards rated "Again" are tracked in `againCardIndices` during the study session and, once the initial due card review list (`dueCardIndices`) is exhausted, are automatically re-queued into `dueCardIndices` for subsequent review within the same session until all missed cards are addressed.
- **`EditCardActivity` (`EditCardActivity.kt`)**: Extracted from `StudyCardActivity` into a dedicated activity handling **Card Editor Mode**. Provides comprehensive card management allowing users to view, add, edit, and delete cards within the deck, persisting changes immediately to the deck file and updating associated progress entries.
- **Layouts**: Organized into clean layout files:
  - `activity_deck_list.xml` for deck listing/folder selection.
  - `activity_study_card.xml` for study sessions.
  - `activity_edit_card.xml`, `item_card_editor.xml`, and `dialog_edit_card.xml` for card editing and management.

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

## Validation Results
- All unit tests pass successfully.
- Gradle build succeeds without issues.
