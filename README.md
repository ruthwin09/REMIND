# 📋 TaskMaster - Professional Android To-Do App with Firebase & Notifications

A modern, production-grade Android To-Do & Task Management application built using **Android Studio**, **Jetpack Compose (Material 3)**, and **Google Firebase** (Authentication, Cloud Firestore, and Firebase Cloud Messaging).

---

## ✨ Features

- 🔐 **Firebase Authentication**:
  - Email & Password registration, login, and password reset.
  - **Instant Guest Mode** (Firebase Anonymous Sign-In) to test all features immediately without registering.
- ⚡ **Real-Time Cloud Firestore Sync**:
  - Live bi-directional updates with automatic offline persistence and background caching.
  - Multi-user isolation (`users/{userId}/tasks/{taskId}`).
- 🔔 **Professional Notification & Reminder System**:
  - **Exact Alarms**: High-priority notifications scheduled using `AlarmManager` with `setExactAndAllowWhileIdle`.
  - **Interactive Action Buttons**: Directly "✓ Mark as Done" or "⏱ Snooze 10m" from the notification drawer without opening the app.
  - **Reboot Resilience**: `BootReceiver` automatically reschedules pending task alarms when the device is rebooted.
  - **FCM Push Notifications**: Ready for server-side push notifications with `FirebaseMessagingService`.
  - **One-Tap In-App Test**: A dedicated test button in the top bar allows verifying notification permissions and delivery immediately.
  - **Android 13+ Support**: Native runtime permission flow for `POST_NOTIFICATIONS` and `SCHEDULE_EXACT_ALARM`.
- 📊 **Progress Dashboard**:
  - Visual completion bar showing the percentage of completed tasks and active pending high-priority items.
- 🔍 **Search, Filtering & Sorting**:
  - Real-time search across task titles and descriptions.
  - Filter tabs: **All**, **Today**, **Upcoming**, **Done**.
  - Category tags: **Work**, **Personal**, **Study**, **Health**, **Shopping**, **Urgent**, **Other**.
  - Sorting: By **Due Date**, **Priority**, **Newest**, or **Alphabetical (A-Z)**.
- 🎨 **Modern Material 3 Design**:
  - Beautiful Indigo & Cyan color scheme.
  - Full Light & Dark theme support.
  - Date & Time pickers, priority chips, swipe-to-delete, and quick Undo snackbars.

---

## 🛠 Tech Stack

| Component | Technology |
|---|---|
| **Language** | Kotlin 2.0 |
| **UI Framework** | Jetpack Compose + Material 3 |
| **Architecture** | MVVM + Clean Architecture + Repository Pattern |
| **Asynchronous** | Kotlin Coroutines & Flow |
| **Authentication** | Firebase Authentication (Email/Password & Anonymous) |
| **Database** | Firebase Cloud Firestore (with Offline Persistence) |
| **Cloud Messaging** | Firebase Cloud Messaging (FCM) |
| **Scheduling** | Android `AlarmManager` + `BroadcastReceiver` + `NotificationManagerCompat` |
| **Target SDK** | Android 15 (API 35), Min SDK 26 (Android 8.0 Oreo) |

---

## 🚀 Getting Started

### 1. Open in Android Studio
1. Launch **Android Studio**.
2. Select **File > Open...** (or click **Open** on the welcome screen).
3. Navigate to `d:\TO-DO` and click **OK**.
4. Android Studio will automatically recognize the Gradle project and download the required dependencies.

---

### 2. Connect Your Firebase Project

The project comes with a placeholder `google-services.json` so it is ready to compile and run. To connect your personal Firebase backend:

1. Go to the [Firebase Console](https://console.firebase.google.com/).
2. Click **Add project** (or select an existing project) and name it (e.g. `TaskMaster`).
3. In the Project Overview page, click the **Android** icon to add an Android app.
4. Enter the package name:
   ```text
   com.todoapp.taskmaster
   ```
5. Click **Register app** and download the `google-services.json` file.
6. Replace the placeholder file at:
   ```text
   d:\TO-DO\app\google-services.json
   ```
7. In the Firebase Console left sidebar:
   - Navigate to **Build > Authentication**:
     - Click **Get Started**.
     - In the **Sign-in method** tab, enable **Email/Password** and **Anonymous**.
   - Navigate to **Build > Firestore Database**:
     - Click **Create database**.
     - Start in **Test mode** (or paste the production security rules below).
     - Select your preferred cloud location.

#### Recommended Firestore Security Rules
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/tasks/{taskId} {
      // Allow users to read and write only their own tasks
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

---

### 3. Run the App
1. In Android Studio, select your emulator or connected physical Android device from the device dropdown.
2. Click the green **Run** button (or press `Shift + F10`).
3. On first launch:
   - Tap **"Continue as Guest"** for instant access, or create an account with your email.
   - When prompted for notification permissions, tap **Allow**.
   - Tap the 🔔 **bell icon** in the top bar to test notifications immediately!

---

## 📁 Project Architecture & Directory Structure

```text
d:\TO-DO\
├── app\
│   ├── google-services.json             # Firebase configuration
│   ├── build.gradle.kts                 # App-level dependencies & Compose plugins
│   ├── proguard-rules.pro               # Proguard rules for Firebase models
│   └── src\main\
│       ├── AndroidManifest.xml          # Permissions, receivers & services
│       ├── java\com\todoapp\taskmaster\
│       │   ├── TaskMasterApp.kt         # Application class (offline Firestore & channels)
│       │   ├── data\
│       │   │   ├── model\
│       │   │   │   ├── Task.kt          # Firestore Task data model
│       │   │   │   ├── Priority.kt      # Priority levels (LOW, MEDIUM, HIGH)
│       │   │   │   └── Category.kt      # Categories (Work, Personal, Study, etc.)
│       │   │   └── repository\
│       │   │       ├── AuthRepository.kt# Firebase Auth operations & user Flow
│       │   │       └── TaskRepository.kt# Firestore CRUD, batch delete & real-time Flow
│       │   ├── notification\
│       │   │   ├── NotificationHelper.kt# Exact alarm scheduler & rich notifications
│       │   │   ├── ReminderReceiver.kt  # Handles alarms, snooze, and mark-as-done actions
│       │   │   ├── BootReceiver.kt      # Restores alarms on device reboot
│       │   │   └── FcmService.kt        # Handles Firebase Cloud Messaging push
│       │   └── ui\
│       │       ├── MainActivity.kt      # Navigation root & permission handling
│       │       ├── auth\
│       │       │   ├── AuthViewModel.kt # State machine for Auth & Guest mode
│       │       │   └── AuthScreen.kt    # Sign in, register & guest UI
│       │       ├── tasks\
│       │       │   ├── TaskViewModel.kt # StateFlows for filtering, sorting & stats
│       │       │   ├── TaskListScreen.kt# Main dashboard & task list
│       │       │   ├── TaskItem.kt      # Task card component with strike-through & badges
│       │       │   ├── AddEditTaskSheet.kt # Material 3 bottom sheet with date/time pickers
│       │       │   ├── TaskFilterSortBar.kt# Search, category chips & sort menu
│       │       │   └── TaskStatsCard.kt # Animated progress header card
│       │       ├── components\
│       │       │   └── NotificationPermissionDialog.kt # Android 13+ permission helper
│       │       └── theme\
│       │           ├── Color.kt         # Material 3 colors
│       │           ├── Theme.kt         # Dark/Light theme setup
│       │           └── Type.kt          # Typography styles
│       └── res\
│           ├── drawable\                # Vector icons & notification assets
│           ├── mipmap-anydpi-v26\       # Adaptive app launcher icons
│           └── values\                  # Strings, colors & theme styles
├── build.gradle.kts                     # Project-level plugins & AGP
├── settings.gradle.kts                  # Repositories & project include
└── gradle.properties                   # JVM args & AndroidX flags
```

---

## 🔔 How Notifications Work Under the Hood

1. **Scheduling**:
   When you create or edit a task with a reminder, `TaskViewModel` delegates to `NotificationHelper.scheduleTaskReminder()`.
   Using Android's `AlarmManager.setExactAndAllowWhileIdle()`, the system wakes up at the exact timestamp even in Doze power-saving mode.

2. **Triggering**:
   The OS triggers `ReminderReceiver`, which builds a high-priority notification with custom channel vibration and sound.

3. **In-Notification Actions**:
   - **✓ Mark as Done**: Updates Firestore in the background using `goAsync()` without needing to launch the app.
   - **⏱ Snooze 10m**: Automatically reschedules the exact alarm for 10 minutes later.

4. **Reboot Protection**:
   `BootReceiver` listens for `ACTION_BOOT_COMPLETED` and queries Firestore for any active uncompleted tasks that have upcoming reminders, rescheduling their alarms automatically.
