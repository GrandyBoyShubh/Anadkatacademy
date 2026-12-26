# Firebase Cloud Messaging (FCM) Setup — MIT Sir's Anadkat Academy

## What Already Works in the App
- **FCM SDK integrated** (`firebase-messaging`) with `AcademyMessagingService` registered in `AndroidManifest.xml`.
- **3 dedicated Android notification channels** with deep-link tab routing:
  - `anadkat_exam_updates` → opens **Updates** tab
  - `anadkat_fee_reminders` → opens **Fees** tab
  - `anadkat_attendance_alerts` → opens **Attendance** tab
- **Automatic token & topic sync**:
  - Saves device FCM token to Firestore `notificationTokens/{uid}`.
  - Subscribes students to `all_students`, `branch_{branch}`, and `batch_{branch}_{board}_{grade}` (e.g. `batch_gota_gseb_11`).
  - Subscribes teachers to `all_teachers` and `branch_{branch}`.
  - Respects the student's **Alerts** toggle and clears subscriptions on sign-out.
- **Live Firestore triggers**:
  - Marking a student **Absent** or **Late** queues an `ATTENDANCE_ALERT`.
  - Posting an exam update queues an `EXAM_ALERT`.
  - Teachers can tap **Send Fee Reminder Alert** on any student or **Remind Pending Fees** in bulk to queue `FEE_REMINDER` alerts.
  - While the app is active, students also receive instant OS tray notifications directly from Firestore listeners.

## Enable Background / App-Killed Push Delivery
AI Studio does not deploy Firebase Cloud Functions automatically. To dispatch real FCM pushes when the app is closed or in the background:

1. Open Firebase Console for project **`gen-lang-client-0151247578`** and upgrade to the **Blaze (pay-as-you-go)** plan (Cloud Functions has a generous free tier).
2. Confirm **Firebase Cloud Messaging API (V1)** is enabled under **Project Settings → Cloud Messaging**.
3. From your local machine with Firebase CLI installed, deploy the ready-to-use function in `functions/`:
   ```bash
   cd functions
   npm install
   cd ..
   firebase deploy --only functions --project gen-lang-client-0151247578
   ```
   The function listens on `pushNotifications/{notificationId}` in the named database:
   `ai-studio-android-anadkata-6bdb4fc5-7879-4452-8fb2-06bd2fc6cbfb`

## Send a Quick Test Push Without Cloud Functions
1. Open the student **Updates & Profile → My Profile** tab and tap **Copy FCM Token**.
2. In **Firebase Console → Messaging → Create your first campaign → Firebase Notification messages**:
   - Paste the copied token under **Send test message**, **or**
   - Target a topic such as `all_students`, `branch_gota`, `branch_ggc`, `branch_new_ranip`, or `batch_gota_gseb_11`.
3. Optional custom data keys for deep-linking:
   - `type`: `EXAM_ALERT` | `FEE_REMINDER` | `ATTENDANCE_ALERT`
   - `targetTab`: `updates` | `fees` | `attendance`
   - `channelId`: `anadkat_exam_updates` | `anadkat_fee_reminders` | `anadkat_attendance_alerts`
