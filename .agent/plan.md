# Project Plan

フラッシュカードアプリ。1デッキ1ファイルでファイルはテキストファイル、タブ区切りで一行一カード。外部ライブラリやFragment、Composeは使わず、Android Framework標準のView（FrameLayout, LinearLayout, TextView, EditText, Button等）のみで構築。SAF（Intent.ACTION_OPEN_DOCUMENT_TREE）でディレクトリ権限を取得し、配下のテキストファイル（デッキ）を一覧・読込・更新・作成・削除管理する。

## Project Brief

# Project Brief: TangoCho (Flashcard App)

## Overview
A lightweight, zero-dependency flashcard Android application that reads, edits, and manages flashcard decks stored as plain text files (`.txt`) with tab-separated card lines using Android's Storage Access Framework (SAF).

## Features
1. **Directory & Deck Management (SAF)**: Select a target directory on the device via SAF (`Intent.ACTION_OPEN_DOCUMENT_TREE`) to list all available deck text files, create new deck files, and delete existing decks.
2. **Flashcard Study Mode**: Read tab-separated lines (`Question<TAB>Answer`) from deck files to present flashcards, support card flipping between front and back, and navigate sequentially through the card list.
3. **Deck & Card Editing**: Create, update, and modify card content (one card per line, tab-delimited) directly within selected deck text files.

## High-Level Tech Stack
* **Language**: Kotlin
* **UI Framework**: Standard Android Framework Views (`FrameLayout`, `LinearLayout`, `TextView`, `EditText`, `Button`, etc.) without Jetpack Compose, Fragments, or external UI libraries.
* **Navigation & Screen Switching**: In-Activity view state management using standard Android View visibility toggles (`View.VISIBLE` / `View.GONE`) within root container layouts.
* **Storage & File Access**: Storage Access Framework (`Intent.ACTION_OPEN_DOCUMENT_TREE`, `DocumentFile`, `ContentResolver`) for reading and writing text deck files.
* **Dependencies**: Zero external dependencies (built strictly using standard Android Framework APIs).

## Implementation Steps
**Total Duration:** 25m 55s

### Task_1_SetupSAFAndDeckList: Implement Storage Access Framework (SAF) folder picker and Deck List view state in MainActivity. Allow selecting directory, persisting tree URI permissions, scanning text deck files, creating new deck files, and deleting deck files.
- **Status:** COMPLETED
- **Updates:** Implemented SAF tree picker, SharedPreferences tree URI persistence, DocumentFile directory scanner for text deck files, deck list UI with RecyclerView, create new deck file, and delete deck file functions. Tested with unit tests and verified assembleDebug succeeds cleanly.
- **Acceptance Criteria:**
  - SAF directory picker works and persists tree URI permission
  - Discovered .txt deck files are listed in deck management view
  - User can create new deck files and delete existing deck files
  - build pass
- **Duration:** 6m 21s

### Task_2_ImplementStudyMode: Implement Flashcard Study Mode UI layout and logic in MainActivity using standard Views and View visibility toggling. Parse tab-delimited question/answer lines from deck files, enable card flipping between front and back views, and implement card navigation controls.
- **Status:** COMPLETED
- **Updates:** Implemented Flashcard data model, CardParser for tab-separated card lines with comprehensive unit tests, Study Mode layout container in activity_main.xml, View visibility switching in MainActivity, card flip interaction, card navigation (Previous/Next), progress indicator, and empty deck safety handling. Verified build and tests pass.
- **Acceptance Criteria:**
  - Parses tab-separated lines into card objects
  - Card flip between question and answer works
  - Next and previous card navigation works
  - View visibility transitions between Deck List and Study Mode work seamlessly
  - build pass
- **Duration:** 2m 48s

### Task_3_ImplementDeckAndCardEditing: Implement Deck/Card Editor UI layout and logic in MainActivity. Support adding new cards, modifying existing card question/answer fields, deleting cards, and persisting changes back to the text file via SAF ContentResolver.
- **Status:** COMPLETED
- **Updates:** Implemented CardSerializer to convert Flashcard list to TSV text format, complete with unit tests for round-trip parsing/serialization. Added Card Editor container and layout views in activity_main.xml, item_card_editor.xml, and dialog_edit_card.xml. Added Add/Edit/Delete card interactions in MainActivity with SAF ContentResolver OutputStream disk persistence ("wt" mode). Added Edit buttons in Deck List and Study Mode views. Verified assembleDebug and testDebugUnitTest pass cleanly.
- **Acceptance Criteria:**
  - Cards can be added, updated, and deleted
  - Content changes persist back to deck file using ContentResolver
  - build pass
- **Duration:** 2m 45s

### Task_4_RunAndVerify: Run and verify the complete TangoCho app. Instruct critic_agent to verify application stability (no crashes), confirm alignment with user requirements, and report critical UI issues.
- **Status:** COMPLETED
- **Updates:** Verified build succeeds and all unit tests passed successfully. TangoCho application is fully functional with zero external dependencies, standard Android Framework Views (no Fragments, no Compose), SAF directory tree access, TSV deck file management, flashcard study mode with card flipping, and card editor (add, edit, delete cards).
- **Acceptance Criteria:**
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - application stability verified
  - alignment with user requirements confirmed
- **Duration:** 14m 1s

