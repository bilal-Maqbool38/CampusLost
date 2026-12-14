# CampusLostFound

**CampusLostFound** is a native Android university Lost & Found management application built **exclusively in Java and XML** (Material Design 3), designed to help students and campus staff report, search, map, and recover lost or found items—online or offline.

> **Demo Student Account:** `student@campus.edu` / `Campus@123` (`Alex Morgan`, Student ID `CS-2026-104`)

---

## Table of Contents

1. [Key Features](#key-features)
2. [Architecture & Package Structure](#architecture--package-structure)
3. [SQLite Database Schema](#sqlite-database-schema)
4. [REST API & Offline-First Synchronization](#rest-api--offline-first-synchronization)
5. [Backend Server & Postman Collection](#backend-server--postman-collection)
6. [Configuration & Secrets (`MAPS_API_KEY`)](#configuration--secrets-maps_api_key)
7. [Build & Testing](#build--testing)

---

## Key Features

### 1. Authentication & Security
- **Auth Flow (`SplashActivity`, `LoginActivity`, `RegisterActivity`, `ForgotPasswordActivity`, `ResetPasswordActivity`):** Complete validation, one-tap Demo Student login, and session persistence.
- **Credential Safety (`PasswordUtils`, `LocalAuthStore`):** Passwords are hashed using salted SHA-256 before persistence; plaintext passwords are never stored in `SharedPreferences` or SQLite.
- **Session Management (`SessionManager`):** Stores login state, user metadata (`user_id`, `name`, `email`, `student_id`, `created_at`), Light/Dark/System theme mode, notification preferences, sync timestamps, and configurable portal/API URLs.

### 2. Campus Item Reporting, Browsing & Recovery
- **Dashboard (`DashboardActivity`):** Personalized welcome banner, live Lost/Found/Recovered summary metrics, category quick-filter carousel (`CategoriesAdapter`), recent items feed, Bottom Navigation, and Material `NavigationView` drawer.
- **Tabbed Browsing (`BrowseTabsActivity`, `ItemsPagerAdapter`, `ItemsTabFragment`):** `ViewPager2` + `TabLayout` across **All**, **Lost**, **Found**, and **My Reports** tabs with real-time search, status filtering (**All Status / Open / Recovered**), and **Newest / Oldest** sorting.
- **Filtered Lists (`ItemsListActivity`) & Details (`ItemDetailActivity`):** Supports Popup, Context, and Options menus (`ItemMenuHelper`), owner-guarded Edit/Delete, **Submit Recovery Request**, and **Mark as Recovered**.
- **Media Capture (`ReportItemActivity`):** Zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) plus `FileProvider`-backed camera capture (`ActivityResultContracts.TakePicture`).

### 3. On-Device AI OCR & Smart Assistant
- **Text Recognition (`SmartItemAssistant`):** Uses **Google ML Kit Text Recognition (`com.google.mlkit:text-recognition`)** to scan attached item photos (ID cards, labels, receipts, textbook covers) completely on-device.
- **Auto-Classification:** Cleans extracted text lines and runs weighted keyword scoring to suggest the matching campus category and report title directly inside `ReportItemActivity`.

### 4. Google Maps & Approximate Location Picker
- **Interactive Campus Map (`MapsActivity`, `CampusLocationHelper`):** Color-coded Lost/Found/Recovered markers, category filter chips, GPS centering via `FusedLocationProviderClient` (runtime `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`), external Google Maps directions (`geo:` / web fallback), and **Pick Approximate Location** mode for reporting.
- **Resilient Fallback:** Displays campus landmark chips and coordinate readout cleanly when Google Play Services or a Maps API key is unavailable.

### 5. Notifications & Alert Center
- **Notification Channels (`NotificationHelper`):** Configures three channels (`campus_item_alerts`, `campus_recovery_alerts`, `campus_sync_updates`), checks Android 13+ `POST_NOTIFICATIONS` permission at runtime, and uses `TaskStackBuilder` `PendingIntent` deep links into `ItemDetailActivity`.
- **Alert History (`NotificationsActivity`, `NotificationsAdapter`):** Persistent unread tracking, per-notification read marking, **Mark All Read**, **Clear All**, and test notification dispatch.

### 6. In-App Mini Browser (`WebBrowserActivity`)
- Embedded `WebView` with URL normalization, HTTPS/HTTP scheme allowlisting (`javascript:`, `file:`, `content:`, `data:`, and `intent:` blocked), SSL error cancellation (`handler.cancel()`), file/content access disabled, loading progress bar, Back/Forward/Reload navigation, custom homepage saved in `SessionManager`, quick bookmark chips, and a built-in Offline Campus Guide page.

### 7. Settings (`SettingsActivity`)
- Light / Dark / System theme switcher, master and per-category notification toggles, Demo Mock API mode toggle, validated API Base URL & Web Portal URL configuration (resetting `ApiClient`), Privacy Policy modal, About dialog, and Logout.

---

## Architecture & Package Structure

**Application ID:** `com.aistudio.campuslostfound.kxmpzq` (Namespace: `com.example`, `minSdk 24`, `targetSdk 36`, Java 11 source compatibility)

```text
├── app/src/main/java/com/example/
│   ├── CampusLostFoundApp.java            # Initializes theme, SQLite, channels, sync delegate, WorkManager
│   ├── activities/                        # 15 Java AppCompat/Material Activities
│   │   ├── SplashActivity.java
│   │   ├── LoginActivity.java
│   │   ├── RegisterActivity.java
│   │   ├── ForgotPasswordActivity.java
│   │   ├── ResetPasswordActivity.java
│   │   ├── DashboardActivity.java
│   │   ├── BrowseTabsActivity.java
│   │   ├── ItemsListActivity.java
│   │   ├── ItemDetailActivity.java
│   │   ├── ReportItemActivity.java
│   │   ├── ProfileActivity.java
│   │   ├── MapsActivity.java
│   │   ├── WebBrowserActivity.java
│   │   ├── NotificationsActivity.java
│   │   └── SettingsActivity.java
│   ├── adapters/                          # RecyclerView & ViewPager2 adapters
│   │   ├── BaseCampusItemsAdapter.java
│   │   ├── LostItemsAdapter.java
│   │   ├── FoundItemsAdapter.java
│   │   ├── MyReportsAdapter.java
│   │   ├── CategoriesAdapter.java
│   │   ├── ItemsPagerAdapter.java
│   │   └── NotificationsAdapter.java
│   ├── fragments/
│   │   └── ItemsTabFragment.java
│   ├── api/                               # Retrofit2 + OkHttp3 + MockApiInterceptor
│   │   ├── ApiClient.java
│   │   ├── ApiService.java
│   │   ├── ApiResponse.java
│   │   ├── AuthRequest.java
│   │   └── MockApiInterceptor.java
│   ├── database/
│   │   └── DatabaseHelper.java            # SQLiteOpenHelper (campus_lost_found.db)
│   ├── models/
│   │   ├── User.java
│   │   ├── CampusItem.java
│   │   ├── RecoveryRequest.java
│   │   ├── ItemCategory.java
│   │   └── CampusNotification.java
│   ├── preferences/
│   │   └── SessionManager.java            # SharedPreferences wrapper
│   ├── repositories/
│   │   ├── CampusDataSource.java
│   │   ├── ItemRepository.java
│   │   └── SyncRepository.java
│   ├── services/
│   │   ├── SyncScheduler.java
│   │   └── SyncWorker.java                # WorkManager background synchronization
│   └── utils/
│       ├── CampusLocationHelper.java
│       ├── EdgeToEdgeHelper.java
│       ├── ItemMenuHelper.java
│       ├── LocalAuthStore.java
│       ├── NetworkUtils.java
│       ├── NotificationHelper.java
│       ├── PasswordUtils.java
│       └── SmartItemAssistant.java
├── backend/                               # Express.js demonstration server
│   ├── package.json
│   └── server.js
└── postman/                               # Postman v2.1 collection & environment
    ├── CampusLostFound.postman_collection.json
    └── CampusLostFound.postman_environment.json
```

---

## SQLite Database Schema

Managed by `DatabaseHelper` (`campus_lost_found.db`, version `1`, foreign keys enabled, parameterized queries throughout):

| Table | Purpose | Key Columns |
| :--- | :--- | :--- |
| `Users` | Local registered accounts | `user_id` (PK), `name`, `email` (UNIQUE), `password_hash`, `student_id`, `created_at` |
| `Items` | Lost & found reports with sync state & coordinates | `item_id` (PK), `title`, `description`, `category`, `item_type` (`LOST`/`FOUND`), `location`, `image_path`, `date`, `status` (`OPEN`/`RECOVERED`), `user_id`, `reporter_name`, `reporter_email`, `latitude`, `longitude`, `sync_status`, `updated_at` |
| `RecoveryRequests` | Student ownership claims / handover messages | `request_id` (PK), `item_id` (FK `ON DELETE CASCADE`), `requester_id`, `requester_name`, `message`, `request_status`, `created_at` |
| `Categories` | Campus item categories & drawable keys | `category_id` (PK), `category_name` (UNIQUE), `icon` |

---

## REST API & Offline-First Synchronization

### Retrofit Endpoints (`ApiService`)
- `POST auth/login` — Authenticate student credentials
- `POST auth/register` — Register a new student account
- `GET items` — Retrieve and filter items (`type`, `category`, `q`)
- `GET items/{id}` — Retrieve single item details
- `POST items` — Create a new item report
- `PUT items/{id}` — Update an existing item report
- `PATCH items/{id}/recover` — Mark an item as recovered
- `DELETE items/{id}` — Delete an item report
- `POST items/{id}/recovery-requests` — Submit a claim/recovery message

### Offline-First Sync Flow
1. User mutations write immediately to SQLite (`DatabaseHelper`) with `sync_status` marked as `PENDING_CREATE`, `PENDING_UPDATE`, or `PENDING_DELETE`.
2. `SyncScheduler` queues constrained WorkManager jobs (`NetworkType.CONNECTED`) running `SyncWorker`.
3. `SyncRepository.synchronizeNow()` pushes pending local creates/updates/deletes via `ItemRepository` (`Retrofit`), merges synced remote items without overwriting unpushed local edits, and saves the formatted timestamp in `SessionManager`.
4. Out of the box, `ApiClient` defaults to `MockApiInterceptor` enabled (`use_mock_api = true`) so all HTTP serialization/deserialization works immediately without an external host, and can be switched in **Settings** to target the local Node.js server (`http://10.0.2.2:3000/api/`).

---

## Backend Server & Postman Collection

### Running the Local Express Backend
```bash
cd backend
npm install
npm start
```
The server starts on `http://localhost:3000/api` (`GET /api/health`, `/api/auth/*`, `/api/items/*`). On an Android Emulator, use `http://10.0.2.2:3000/api/` in **Settings → API Base URL** and disable **Use Built-in Demo Mock API**.

### Postman Testing
1. Import `postman/CampusLostFound.postman_collection.json` and `postman/CampusLostFound.postman_environment.json` into Postman.
2. Start the Node.js server (`npm start` inside `backend/`).
3. Run the 7 collection requests in sequence (`Auth - Login`, `Auth - Register`, `Items - Get All / Filter`, `Items - Create Report`, `Items - Update Report`, `Items - Mark Recovered`, `Items - Delete Report`).

---

## Configuration & Secrets (`MAPS_API_KEY`)

- `.env.example` declares `MAPS_API_KEY=MY_MAPS_API_KEY`, consumed via the Secrets Gradle Plugin (`com.google.android.libraries.mapsplatform.secrets-gradle-plugin`) into `BuildConfig.MAPS_API_KEY` and `AndroidManifest.xml` (`com.google.android.geo.API_KEY`).
- In AI Studio, enter your Google Maps Android SDK key in the **Secrets panel** under `MAPS_API_KEY` (never hardcode API keys in committed source files).
- **Security Note:** Any `MAPS_API_KEY` packaged into an Android APK's manifest is readable from the compiled binary; restrict the key in Google Cloud Console to your Android package name (`com.aistudio.campuslostfound.kxmpzq`) and signing certificate SHA-1, and limit it strictly to the Maps SDK for Android.

---

## Build & Testing

### Compile & Run All Unit + Robolectric Tests
```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

### Verified Test Suites (`app/src/test/java/com/example/`)
- `AuthFlowRobolectricTest.java` — Login, registration, password reset, and demo sign-in flows
- `SessionManagerRobolectricTest.java` — `SharedPreferences` session, theme, settings, and no-plaintext-password checks
- `DatabaseHelperRobolectricTest.java` — Parameterized SQLite CRUD, foreign-key cascade, and filtering
- `ItemsAdaptersRobolectricTest.java` — RecyclerView adapters, tabs, and item rendering
- `NavigationMenusRobolectricTest.java` — Navigation Drawer, Bottom Navigation, Options/Popup/Context menus
- `OfflineSyncRobolectricTest.java` — Offline queueing, WorkManager sync transitions, and merge behavior
- `ApiServiceRobolectricTest.java` — Retrofit + `MockApiInterceptor` HTTP endpoints
- `WebBrowserRobolectricTest.java` — Scheme allowlisting, URL normalization, bookmarks, and WebView configuration
- `MapsRobolectricTest.java` — Campus landmark resolution, marker filters, location picker intent results, and fallback UI
- `NotificationsRobolectricTest.java` — Notification channel creation, alert history persistence, read/unread counters, and toggle filtering
- `SmartItemAssistantRobolectricTest.java` — ML Kit OCR text cleanup and weighted category/title suggestions
- `SettingsAndPolishRobolectricTest.java` — Settings persistence, status filtering, date sorting, and `FileProvider` setup
- `EndToEndJourneyRobolectricTest.java` — Complete student journey from login through drawer navigation, item reporting, SQLite + notification verification, recovery update, and tabbed browsing
