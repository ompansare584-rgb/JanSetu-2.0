# JanSetu 2.0

**One City. One Platform. Better Civic Services.**

JanSetu 2.0 is a multilingual Android civic infrastructure reporting, issue intelligence, and transparent resolution platform built with Kotlin, Jetpack Compose, Material Design 3, Firebase Authentication, Cloud Firestore, Firebase App Check, and Firebase AI Logic (Gemini).

> **Prototype Disclaimer:** JanSetu 2.0 is a scalable civic technology prototype. It is not an official municipal or government service and does not perform official municipal dispatch. AI-generated triage results are advisory and require human verification.

## Core Capabilities

### Citizen Experience
- **6 City-Wide Civic Categories & Subcategories**: Road Infrastructure, Sanitation & Waste Management, Water Supply & Drainage, Electricity & Street Infrastructure, Public Spaces & Facilities, and Other Civic Issues.
- **Multilingual UI (`English`, `हिन्दी`, `मराठी`)**: Real-time language switching persisted to the authenticated user profile, plus multilingual voice dictation via `RecognizerIntent`.
- **Interactive Location & Mapping**: GPS lookup, Android 13+ async `Geocoder` search, city zone presets, interactive map pin placement, Google Maps deep-link, and a live `CivicIssueMapView` plotting geo-pinned reports and community clusters.
- **Zero-Permission Photo Picker & Camera Capture**: Attach up to 4 evidence photos via `PickMultipleVisualMedia` or camera capture without requesting broad storage permissions.
- **Multimodal Gemini AI Triage & Inline Civic Assistant**: Uses `Firebase.ai` (`gemini-3.8-flash`) with strict structured JSON output (analyzing complaint text + attached photo) and a streaming multilingual AI Q&A assistant.
- **PII-Sanitized Public Tracking & Post-Resolution Feedback**: 6-stage lifecycle timeline (plus explicit Rejection branch), private contact isolation, and citizen 1–5 star verification feedback once resolved.

### Administrator Control Centre (RBAC-Protected)
- **Zero-Trust Role Separation**: Citizen views and Officer Control Centre are strictly separated. Officer mode is gated by `/admins/{uid}` or verified admin allowlist verified in Cloud Firestore Security Rules.
- **Operations Overview**: Live summary cards, data-driven category donut chart, priority distribution bar chart, real-time timeline audit log, and urgent queue alerts.
- **Full Operational Workflows**: Status lifecycle transitions with mandatory rejection reason validation, priority override with audit reason, department assignment/reassignment, private internal officer notes, resolution photo evidence, and interactive duplicate cluster review (`Confirm Duplicate`, `In Progress`, `Resolve`, `Separate Issues`).
- **Civic Analytics**: Resolution rate, high/critical share, active issue clusters, average resolution hours, and full category/status/priority distributions.

## Build & Testing

- **Compile Kotlin**: `gradle :app:compileDebugKotlin`
- **Run Unit & Robolectric Tests**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Firestore Security Rules Emulator Tests**:
  ```bash
  firebase emulators:exec --only firestore "node --test firestore.test.js"
  ```
