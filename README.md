# EventPulse
#Existing project demo video https://www.youtube.com/watch?v=1WHdwkIvPak&t=47s

EventPulse is an Android app for discovering events, booking tickets, and managing event listings. It supports attendee, organizer, and administrator workflows, with Firebase used for account and event data.

## Features

- **Attendees:** Create an account, browse and search events, view event details, book tickets, and view or download tickets with QR codes.
- **Organizers:** Create events and access an organizer dashboard to manage event activity.
- **Administrators:** Review event and organizer approvals, manage users, and manage event listings.
- **Reminders:** Schedule a local notification reminder before a booked event.

## Tech stack

- Kotlin and Jetpack Compose
- Android Navigation Compose
- Firebase Authentication and Cloud Firestore
- WorkManager for scheduled reminders
- ZXing for ticket QR codes

## Requirements

- Android Studio with Android SDK 35 installed
- JDK 17
- An Android device or emulator running Android 7.0 (API 24) or later
- A Firebase project configured for the app

## Firebase setup

1. Create a Firebase project and register an Android app with the package name `com.org.debrebirhan.eventpulse`.
2. Download that app's `google-services.json` and place it in the `app/` directory.
3. Enable **Email/Password** sign-in in Firebase Authentication and create a Cloud Firestore database.
4. Configure Firestore security rules for your app's user, event, and booking data before deploying or using real accounts.

The app reads and writes the `users`, `events`, and `bookings` collections. Keep Firebase credentials and production security rules specific to your own project.

## Build and run

Open the project in Android Studio and run the `app` configuration on a device or emulator. You can also build a debug APK from the project root:

```bash
./gradlew assembleDebug
```

Run local unit tests with:

```bash
./gradlew test
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Project layout

```text
app/src/main/java/com/org/debrebirhan/eventpulse/
├── data/          # Models and Firebase repositories
├── navigation/    # Navigation items
├── notification/  # Notification helper and reminder worker
├── ui/            # Compose screens and app navigation
└── viewmodel/     # Authentication, event, and admin state
```

## Payment status

The checkout screen currently presents payment-method choices but does not connect to a payment provider. Tapping **Pay Now** follows the app's simulated success flow and saves a confirmed booking in Firestore. Do not treat it as a real payment integration.
