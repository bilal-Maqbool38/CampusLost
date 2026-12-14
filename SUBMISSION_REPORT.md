# CampusLostFound — University Assignment Submission Document

**Application Name:** CampusLostFound  
**Application ID:** `com.aistudio.campuslostfound.kxmpzq` (`namespace = "com.example"`)  
**Implementation Stack:** Native Android (Java 11 + XML Layouts, Material Design 3, `minSdk 24`, `targetSdk 36`)  
**Seeded Demo Credentials:** `student@campus.edu` / `Campus@123` (`Alex Morgan`, `usr_demo_001`)

---

## 1. Assignment 2 — Core UI, Authentication & Multi-Screen Workflows

CampusLostFound implements a full university Lost & Found workflow structured around responsive Material Design 3 XML layouts (`ConstraintLayout`, `CoordinatorLayout`, `MaterialCardView`, `TextInputLayout`, and `EdgeToEdgeHelper` window-inset handling):

| Screen | Activity & Layout | Responsibilities |
| :--- | :--- | :--- |
| **Splash** | `SplashActivity` (`activity_splash.xml`) | Branded launch screen routing authenticated users to `DashboardActivity` and unauthenticated users to `LoginActivity`. |
| **Login** | `LoginActivity` (`activity_login.xml`) | Email/password validation, **Remember Me** persistence, salted SHA-256 verification (`LocalAuthStore` + `PasswordUtils`), and one-tap **Demo Student** login. |
| **Register** | `RegisterActivity` (`activity_register.xml`) | Account creation with student ID, duplicate-email checks, and salted SHA-256 hashing into SQLite. |
| **Password Recovery** | `ForgotPasswordActivity`, `ResetPasswordActivity` | Verified email lookup and password update flow (`DatabaseHelper.updateUserPassword`). |
| **Dashboard** | `DashboardActivity` (`activity_dashboard.xml`) | Welcome banner, live Lost/Found/Recovered counters, horizontal category strip, recent items list, FAB, Bottom Navigation, and Navigation Drawer. |
| **Report / Edit Item** | `ReportItemActivity` (`activity_report_item.xml`) | Lost/Found type toggle, category dropdown, Photo Picker (`PickVisualMedia`), Camera capture (`TakePicture` + `FileProvider`), Map location picker, and on-device ML Kit OCR scan. |
| **Item Detail** | `ItemDetailActivity` (`activity_item_detail.xml`) | Item metadata, attached image preview, **View on Map / Directions**, **Submit Recovery Request**, owner-only **Edit / Delete**, and **Mark as Recovered**. |
| **Profile** | `ProfileActivity` (`activity_profile.xml`) | Displays active student details, personal report statistics, and logout action. |

---

## 2. Assignment 3 — Adapters, Tabs, Dynamic Lists, Menus & Navigation *(Concise 2–3 Page Summary)*

### 2.1 Custom Adapters & Dynamic `RecyclerView` Architecture
All scrollable feeds use `RecyclerView` backed by specialized adapters sharing a common contract in `BaseCampusItemsAdapter` (`item_campus_item.xml`, `item_recent_preview.xml`):
- **`LostItemsAdapter` & `FoundItemsAdapter`:** Extend `BaseCampusItemsAdapter` to render status badges (`OPEN` / `RECOVERED`), category pills, campus location strings, timestamps, and item thumbnails for lost and found feeds.
- **`MyReportsAdapter`:** Highlights reports owned by the currently signed-in student (`user_id` match) and exposes owner actions via inline overflow buttons and long-press context triggers.
- **`CategoriesAdapter` (`item_category_chip.xml`):** Powers the interactive horizontal category filter bar on `DashboardActivity` (`All`, `Electronics`, `ID & Cards`, `Books & Notes`, `Keys & Bags`, `Accessories`, `Other`).
- **`NotificationsAdapter` (`item_notification.xml`):** Displays alert type icons, unread indicators, and click-to-read routing in `NotificationsActivity`.

### 2.2 Multi-Tab Browsing (`TabLayout` + `ViewPager2`)
`BrowseTabsActivity` (`activity_browse_tabs.xml`) pairs `TabLayout` with `ViewPager2` via `ItemsPagerAdapter`, hosting four reusable `ItemsTabFragment` (`fragment_items_tab.xml`) instances:
1. **All Items** (`TAB_ALL`)
2. **Lost** (`TAB_LOST`)
3. **Found** (`TAB_FOUND`)
4. **My Reports** (`TAB_MINE`)

Both `ItemsTabFragment` and `ItemsListActivity` (`activity_items_list.xml`) share real-time keyword search (`SearchView` / input filtering), **All Status / Open / Recovered** filter chips, and **Newest / Oldest** date sorting via `CampusDataSource.filterAndSortItems(...)`.

### 2.3 Navigation & Menus (`ItemMenuHelper`)
- **Navigation Drawer (`menu_nav_drawer.xml`, `nav_header_main.xml`) & Bottom Navigation (`menu_bottom_nav.xml`):** Connect `DashboardActivity` seamlessly to Browse Tabs, Report Item, Campus Map, Mini Browser, Notifications, Settings, Profile, and Logout.
- **Options Menu (`menu_options_main.xml`):** Toolbar overflow menu supporting Home, Profile, Settings, Refresh, About dialog, and Logout confirmation across list/detail screens.
- **Popup & Context Menus (`menu_item_popup.xml`, `menu_item_context.xml`):** Centralized in `ItemMenuHelper` for quick View Details, Edit (owner-checked), Mark Recovered, Share (`Intent.ACTION_SEND`), and Delete confirmation.

---

## 3. Assignment 4 — Persistence, Networking, Offline Sync & Platform Integrations

### 3.1 `SharedPreferences` (`SessionManager`)
`SessionManager` (`campus_lost_found_session_prefs`) manages login state (`is_logged_in`, `remember_session`), profile metadata (`user_id`, `user_name`, `user_email`, `student_id`, `created_at`), Light/Dark/System theme mode, master and per-category notification toggles, last sync timestamp, custom WebView URL, API Base URL, and `use_mock_api` flag. Plaintext passwords are never stored.

### 3.2 `SQLiteOpenHelper` (`DatabaseHelper`)
`DatabaseHelper` manages `campus_lost_found.db` (version 1, foreign keys enabled, parameterized queries only) with four tables:
- **`Users`**: `user_id` (PK), `name`, `email` (UNIQUE), `password_hash` (salted SHA-256), `student_id`, `created_at`.
- **`Items`**: `item_id` (PK), `title`, `description`, `category`, `item_type` (`LOST`/`FOUND`), `location`, `image_path`, `date`, `status` (`OPEN`/`RECOVERED`), `user_id`, `reporter_name`, `reporter_email`, `latitude`, `longitude`, `sync_status`, `updated_at`.
- **`RecoveryRequests`**: `request_id` (PK), `item_id` (FK `ON DELETE CASCADE`), `requester_id`, `requester_name`, `message`, `request_status`, `created_at`.
- **`Categories`**: `category_id` (PK), `category_name` (UNIQUE), `icon`.

### 3.3 Offline-First Synchronization (`WorkManager` + `SyncRepository`)
- Local mutations immediately save to SQLite with `sync_status` set to `PENDING_CREATE`, `PENDING_UPDATE`, or `PENDING_DELETE`.
- `SyncScheduler` schedules both immediate (`OneTimeWorkRequest`) and periodic (15-minute `PeriodicWorkRequest`) `SyncWorker` jobs constrained to `NetworkType.CONNECTED`.
- `SyncRepository.synchronizeNow()` checks connectivity (`NetworkUtils.isOnline`), pushes pending local mutations via `ItemRepository`, pulls remote updates without overwriting unpushed local changes, and logs the sync timestamp.

### 3.4 REST API, Express Backend & Postman Verification
- **Android Client (`api/` package):** `ApiClient` builds Retrofit2 + OkHttp3 with `GsonConverterFactory` and an optional `MockApiInterceptor` so HTTP calls succeed standalone during evaluation or connect directly to a live server via **Settings**. `ApiService` defines `POST auth/login`, `POST auth/register`, `GET items`, `GET items/{id}`, `POST items`, `PUT items/{id}`, `PATCH items/{id}/recover`, `DELETE items/{id}`, and `POST items/{id}/recovery-requests`.
- **Node.js Server (`/backend/server.js`):** Express 4 + CORS backend exposing `/api/health`, `/api/auth/*`, and `/api/items/*` on port `3000`.
- **Postman Suite (`/postman/`):** Includes `CampusLostFound.postman_collection.json` and `CampusLostFound.postman_environment.json` covering all 7 CRUD and Auth workflows.

### 3.5 WebView, Google Maps, Notifications, ML Kit OCR & Settings
- **Mini Browser (`WebBrowserActivity`):** Embedded `WebView` with URL normalization, HTTP/HTTPS scheme allowlist, `SslErrorHandler.cancel()`, disabled file/content access, progress bar, bookmark chips, custom homepage persistence, and a built-in Offline Campus Guide page.
- **Google Maps (`MapsActivity`, `CampusLocationHelper`):** Color-coded markers (Lost/Found/Recovered), filter chips, GPS centering via `FusedLocationProviderClient` (runtime `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`), **Pick Approximate Location** mode, external Google Maps directions, and landmark fallback when `MAPS_API_KEY` or Play Services is absent.
- **Notifications (`NotificationHelper`, `NotificationsActivity`):** Creates 3 channels (`campus_item_alerts`, `campus_recovery_alerts`, `campus_sync_updates`), handles Android 13+ `POST_NOTIFICATIONS` permission at runtime, routes taps via `TaskStackBuilder` `PendingIntent` to `ItemDetailActivity`, and persists alert history.
- **On-Device AI OCR (`SmartItemAssistant`):** Uses ML Kit `TextRecognition` to extract text from attached item photos and score weighted keywords to auto-suggest category and title in `ReportItemActivity`.
- **Settings (`SettingsActivity`):** Theme switcher, notification toggles, Mock/Live API toggle, validated API & Web URLs, Privacy Policy, About, and Logout.

---

## 4. Verification & Test Evidence

All unit and Robolectric Critical User Journey suites in `app/src/test/java/com/example/` pass under `./gradlew :app:testDebugUnitTest`:

| Test Suite | Verified Scope |
| :--- | :--- |
| `AuthFlowRobolectricTest` | Login, registration, password reset, and seeded demo login |
| `SessionManagerRobolectricTest` | `SharedPreferences` session, theme, URL/API settings, no plaintext passwords |
| `DatabaseHelperRobolectricTest` | Parameterized SQLite CRUD, cascade deletes, filtering |
| `ItemsAdaptersRobolectricTest` | `LostItemsAdapter`, `FoundItemsAdapter`, `MyReportsAdapter`, `CategoriesAdapter` |
| `NavigationMenusRobolectricTest` | Drawer, Bottom Navigation, Options/Popup/Context menus |
| `OfflineSyncRobolectricTest` | Offline pending queue, `SyncRepository` merge & timestamp updates |
| `ApiServiceRobolectricTest` | Retrofit `ApiService` endpoints via `MockApiInterceptor` |
| `WebBrowserRobolectricTest` | Scheme blocking, URL normalization, bookmarks, `WebView` config |
| `MapsRobolectricTest` | Landmark resolution, map filters, picker result extras, fallback mode |
| `NotificationsRobolectricTest` | Channel setup, history persistence, read/unread state, preference checks |
| `SmartItemAssistantRobolectricTest` | OCR text cleanup, weighted category classification, title extraction |
| `SettingsAndPolishRobolectricTest` | Settings controls, status filters, date sorting, `FileProvider` authority |
| `EndToEndJourneyRobolectricTest` | Complete flow: Login → Dashboard & Drawer → Smart Report → SQLite & Notification → Recovery → Browse Tabs |

Additional build checks verified cleanly: `compile_applet`, `lint_applet`, and `./gradlew :app:testDebugUnitTest --rerun-tasks`.
