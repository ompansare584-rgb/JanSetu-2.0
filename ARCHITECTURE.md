# JanSetu 2.0 Architecture

## Overview
JanSetu 2.0 follows a clean MVVM-inspired reactive architecture using Kotlin Coroutines, `StateFlow`, Jetpack Compose, Material 3, and Firebase Cloud backend services.

## Layer Breakdown

### 1. Authentication & Role-Based Access (`com.example.auth`)
- **`JanSetuAuthManager`**: Uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption` for explicit login, `GetGoogleIdOption` for silent auto sign-in) paired with `FirebaseAuth`.
- Synchronizes authenticated users into:
  - `/users/{uid}` (displayName, role, preferredLanguage)
  - `/users/{uid}/private/contact` (owner/admin-only PII email isolation)
- Checks `/admins/{uid}` and verified bootstrap admin email to unlock the `Officer Control Centre` (`UserRole.OFFICER`).

### 2. Cloud Data & Clustering Engine (`com.example.data`)
- **`JanSetuRepository`**: Connects to the provisioned Firestore Enterprise database (`ai-studio-android-jansetu-af8663c9-c657-4ab7-ab57-d87c64bd00e1`) using real-time `.snapshots()` listeners for:
  - `complaints` (public/owner queries)
  - `issue_clusters` (community hotspot & duplicate clusters)
  - `announcements` (city-wide municipal updates)
  - Protected subcollections per complaint: `internal_notes` (admin-only), `audit_logs` (admin-only), `private_contact` (owner/admin-only), `feedback` (owner-created after resolution, owner/admin-readable).
- **`IssueClusterEngine`**: Pure Kotlin geospatial (`haversineDistanceMeters`) and multi-signal similarity engine (category, proximity <= 350m, locality overlap, keyword Jaccard similarity, matching evidence URIs, 14-day window), live analytics calculation (`CivicAnalyticsSnapshot`), status transition validation, and public tracking PII sanitization.

### 3. Firebase AI Logic & App Check (`com.example.ai`)
- **`configureAppCheck(context, intent)`** in `MainActivity.kt` configures `DebugAppCheckProviderFactory` (with `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra support) in debug builds and `RecaptchaAppCheckProviderFactory` in release builds.
- **`GeminiAiService`**: Invokes `Firebase.ai.generativeModel("gemini-3.8-flash")` with:
  - Schema-enforced multimodal JSON triage (`analyzeComplaint`, accepting text + optional scaled `Bitmap`, honest uncertainty flags `imageUnclear` / `uncertaintyNote`).
  - Streaming multilingual Q&A (`streamAssistantReply` in English, Hindi, or Marathi).

### 4. Security Rules (`/firestore.rules` & `/firebase-blueprint.json`)
- Schema-validated, zero-trust Firestore Security Rules enforce authentication on all operations, private PII subcollection isolation, admin-only privileged status/priority/department/note/cluster mutations, and mandatory rejection reason validation. Verified locally via `/firestore.test.js`.
