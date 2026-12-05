# EventPulse
#Existing project demo video https://www.youtube.com/watch?v=1WHdwkIvPak&t=47s

EventPulse is a modern Android application designed for discovering local events, booking tickets, managing event listings, and handling administrative approvals. Built with Kotlin and Jetpack Compose, it supports multi-role user workflows (Attendees, Organizers, and Administrators) powered by Firebase Authentication and Cloud Firestore.

---

## 📱 Application Screenshots

### Login & Registration
*Authenticate securely with Email/Password or Google Sign-In, or sign up as an Attendee or Event Organizer.*
![Login Screen](Docs/login.png)
![Registration Screen](Docs/register.png)

### Home & Event Listing
*Browse upcoming events, search by category or keyword, and filter active listings.*
![Home and Event Listing Screens](Docs/home_event.png)

### Event Details & Booking
*View comprehensive event information, date, venue, price, and complete ticket bookings with simulated checkout.*
![Event Details and Booking Screens](Docs/event_detail_booking.png)

### Organizer & Administrator Dashboards
*Organizers can create and manage their events. Administrators can review event approvals, manage users, and oversee all system activities.*
![Organizer and Administrator Dashboards](Docs/dashboards.png)

### Ticket & QR Code
*Access booked tickets offline with dynamically generated QR codes for event check-in, along with automated local notifications.*
![Ticket and QR Code Screens](Docs/ticket_qrcode.png)

---

## 🎥 Demo Video

Watch a complete walkthrough of the EventPulse application workflow:
👉 [EventPulse Demo Video on YouTube / Google Drive](https://www.youtube.com/watch?v=placeholder-eventpulse-demo) *(Replace with your actual screen recording or demo video link)*

---

## 🔄 Application Workflow

EventPulse follows a structured, role-based workflow:

1. **Authentication & Role Routing (`check_role`):**
   - Users log in via Email/Password or Google Sign-In.
   - Upon successful authentication, Firestore is queried for the user's role (`Attendee`, `Organizer`, or `admin`).
   - The app dynamically routes the user to their appropriate dashboard:
     - **Admin** $\rightarrow$ Admin Dashboard (approvals, user management, CRUD operations).
     - **Organizer** $\rightarrow$ Organizer Dashboard (create and manage owned events).
     - **Attendee** $\rightarrow$ Home Screen (explore events, search, book, view tickets).

2. **Attendee Flow:**
   - **Discovery:** Browse the Home screen or search for specific events.
   - **Details & Checkout:** Tap an event to view full details, then proceed to payment checkout.
   - **Tickets & QR:** View confirmed bookings in the "My Tickets" tab, featuring QR codes for entry and local notification reminders.

3. **Organizer Flow:**
   - Create new events with titles, descriptions, dates, prices, and banner images (uploaded via ImgBB API).
   - Track active events and attendee interest.

4. **Administrator Flow:**
   - Review and approve/reject pending events submitted by organizers.
   - Manage platform users and maintain system integrity.

---

## Features

- **Attendees:** Create account, browse/search events, view details, book tickets, generate QR codes, and receive local notifications.
- **Organizers:** Create events and manage event activity via dedicated dashboard.
- **Administrators:** Review event approvals, manage users, and manage all platform events.
- **Reminders:** Schedule local notification reminders before booked events using WorkManager.

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Backend & Database:** Firebase Authentication (Email + Google Sign-In), Cloud Firestore
- **Networking & Media:** OkHttpClient, ImgBB API for image hosting
- **Background Tasks:** WorkManager for event reminders
- **Utilities:** ZXing for QR code generation

## Requirements

- Android Studio with Android SDK 35 installed
- JDK 17
- An Android device or emulator running Android 7.0 (API 24) or later
- A Firebase project configured for the app

## Firebase Setup

1. Create a Firebase project and register an Android app with the package name `com.org.debrebirhan.eventpulse`.
2. Download that app's `google-services.json` and place it in the `app/` directory.
3. Enable **Email/Password** and **Google** sign-in in Firebase Authentication and create a Cloud Firestore database.
4. Configure Firestore security rules for your app using the included [`firestore.rules`](./firestore.rules) file.

### Deploying Firestore Security Rules

You can deploy the [`firestore.rules`](./firestore.rules) security rules using either method below:

* **Option A (Firebase Console):**
  1. Open your [Firebase Console](https://console.firebase.google.com/) and navigate to **Firestore Database** > **Rules**.
  2. Copy the contents of [`firestore.rules`](./firestore.rules) and paste them into the online editor.
  3. Click **Publish**.

* **Option B (Firebase CLI):**
  1. Install Firebase CLI: `npm install -g firebase-tools`
  2. Log in and deploy rules:
     ```bash
     firebase login
     firebase deploy --only firestore:rules
     ```

## Build and Run

Open the project in Android Studio and run the `app` configuration on a device or emulator. You can also build a debug APK from the project root:

```bash
./gradlew assembleDebug
```

Run local unit tests with:

```bash
./gradlew test
```

## Project Layout

```text
├── firestore.rules # Production Firestore Security Rules
└── app/src/main/java/com/org/debrebirhan/eventpulse/
    ├── data/          # Models and Firebase repositories
    ├── navigation/    # Navigation items
    ├── notification/  # Notification helper and reminder worker
    ├── ui/            # Compose screens and app navigation
    └── viewmodel/     # Authentication, event, and admin state
```

## Payment Status

The checkout screen currently presents payment choices but does not connect to a real payment gateway. Tapping **Pay Now** runs a simulated success flow and saves a confirmed booking in Firestore.

