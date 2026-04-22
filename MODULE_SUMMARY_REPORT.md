# LDUL One-Page Module Summary Report

## 1) App Overview
LDUL is an Android learning app for Python practice with lesson progression, quizzes, local compiler execution, profile/streak tracking, Supabase-backed question sync, and Gemini-powered AI help.

## 2) Modules Used (Purpose + Main Responsibility)

1. App Shell / Navigation
- Purpose: Host all screens and bottom navigation.
- Key files:
  - Main activity: app/src/main/java/com/example/ldul/MainActivity.java
  - Navigation graph: app/src/main/res/navigation/nav_graph.xml
- Notes: Also hosts floating AI helper button.

2. Authentication Module
- Purpose: User login/signup/signout using Supabase Auth.
- Key files:
  - UI: app/src/main/java/com/example/ldul/ui/auth/AuthActivity.java
  - Service: app/src/main/java/com/example/ldul/auth/SupabaseAuthManager.java

3. Home Module
- Purpose: Show levels, progress, streak summary, and refresh question bank from Supabase.
- Key files:
  - Fragment: app/src/main/java/com/example/ldul/ui/home/HomeFragment.java
  - ViewModel: app/src/main/java/com/example/ldul/ui/home/HomeViewModel.java
  - Adapter: app/src/main/java/com/example/ldul/ui/home/LevelAdapter.java

4. Lesson Module
- Purpose: Display lesson content for selected level and route to quiz.
- Key files:
  - Fragment: app/src/main/java/com/example/ldul/ui/lesson/LessonFragment.java
  - ViewModel: app/src/main/java/com/example/ldul/ui/lesson/LessonViewModel.java

5. Quiz Module
- Purpose: Run per-level MCQ/code/logic quiz, validate answers, unlock next level.
- Key files:
  - Fragment: app/src/main/java/com/example/ldul/ui/quiz/QuizFragment.java
  - ViewModel: app/src/main/java/com/example/ldul/ui/quiz/QuizViewModel.java
- Notes: AI explanation is manually triggered by user tapping AI Explain in quiz screen.

6. Compiler Module
- Purpose: Run learner Python code locally via Chaquopy, with syntax checks and error tips.
- Key file:
  - app/src/main/java/com/example/ldul/ui/compiler/CompilerFragment.java
- Runtime helper:
  - app/src/main/python/compiler_engine.py

7. Profile Module
- Purpose: Show user identity, streak metrics, completed levels, achievements, and signout.
- Key files:
  - app/src/main/java/com/example/ldul/ui/profile/ProfileFragment.java
  - app/src/main/java/com/example/ldul/ui/profile/ProfileViewModel.java

8. AI Assistant Module
- Purpose: In-app Gemini helper for questions, follow-ups, and explanations.
- Key files:
  - Chat service: app/src/main/java/com/example/ldul/ai/GeminiChatService.java
  - Chat UI: app/src/main/java/com/example/ldul/ui/assistant/GeminiAssistantBottomSheet.java

9. Data + Persistence Module
- Purpose: Central repository and Room persistence (user, levels, lessons, questions).
- Key files:
  - Repository: app/src/main/java/com/example/ldul/data/MainRepository.java
  - DB: app/src/main/java/com/example/ldul/data/AppDatabase.java
  - Entities/DAO: app/src/main/java/com/example/ldul/data/entity and app/src/main/java/com/example/ldul/data/dao

10. Supabase Question Sync Module
- Purpose: Pull per-level CSV question files from Supabase Storage and replace local bank.
- Key file:
  - app/src/main/java/com/example/ldul/data/SupabaseQuestionSyncService.java

11. Notifications Module
- Purpose: Daily reminder scheduling and boot persistence.
- Key files:
  - app/src/main/java/com/example/ldul/notifications/ReminderScheduler.java
  - app/src/main/java/com/example/ldul/notifications/DailyReminderReceiver.java
  - app/src/main/java/com/example/ldul/notifications/BootReceiver.java

## 3) Layouts and Which Module Uses Them

- app/src/main/res/layout/activity_main.xml
  - Used by: App Shell (MainActivity), global navigation, floating AI helper button.

- app/src/main/res/layout/activity_auth.xml
  - Used by: Authentication module (AuthActivity).

- app/src/main/res/layout/fragment_home.xml
  - Used by: Home module (HomeFragment).

- app/src/main/res/layout/item_level.xml
  - Used by: Home module list items (LevelAdapter in RecyclerView).

- app/src/main/res/layout/fragment_lesson.xml
  - Used by: Lesson module (LessonFragment).

- app/src/main/res/layout/fragment_quiz.xml
  - Used by: Quiz module (QuizFragment), includes manual AI Explain action + explanation card.

- app/src/main/res/layout/fragment_compiler.xml
  - Used by: Compiler module (CompilerFragment).

- app/src/main/res/layout/fragment_profile.xml
  - Used by: Profile module (ProfileFragment).

- app/src/main/res/layout/dialog_ai_assistant.xml
  - Used by: AI Assistant chat bottom sheet (GeminiAssistantBottomSheet).

## 4) AI Features: Functionality, Purpose, and Flow

1. Floating AI Helper (Global)
- Purpose: Let learner ask free-form help questions from anywhere in main app shell.
- Trigger: FloatingActionButton in MainActivity.
- UI: Bottom sheet chat dialog with conversation transcript.

2. Conversational Follow-up Support
- Purpose: Keep short conversational context so user can ask follow-up questions.
- How: Bottom sheet stores limited chat history and sends it with the next request.

3. Wrong/Right Answer Explanation in Quiz (On Demand)
- Purpose: Explain learner’s selected answer against correct answer for reinforcement.
- Trigger: User taps AI Explain in quiz after checking answer.
- Behavior: Sends question + learner answer + correctness context; shows explanation inline in quiz.

4. Gemini Model Fallback and Error Handling
- Purpose: Improve reliability across model availability differences.
- How: Service tries candidate models in order, surfaces useful API errors, and handles quota scenarios.

5. Educational Prompt Strategy
- Purpose: Keep responses beginner-friendly.
- Prompt intent: concise explanation, correction when wrong, and understanding-oriented guidance.

## 5) High-Level Architecture Snapshot
- UI Layer: Activities, Fragments, Adapters, ViewBinding.
- State/Logic Layer: ViewModels.
- Data Layer: MainRepository + Room + Supabase sync service.
- Integration Layer: Supabase Auth/Storage + Gemini API + Chaquopy runtime.
- System Services: Notifications (daily reminders, boot restore).

---
Report generated for current codebase state (April 20, 2026).
