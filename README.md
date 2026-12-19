<div align="center">

  # ⚡ EventPulse (HahuEvents)

  **A Modern, Role-Based Android Event Discovery, Ticketing & Management Platform**

  [![Kotlin](https://img.shields.io/badge/Kotlin-1.9.20-7F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
  [![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
  [![Firebase](https://img.shields.io/badge/Firebase-Auth%20%26%20Firestore-FFCA28.svg?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)
  [![Android SDK](https://img.shields.io/badge/Android%20SDK-35-3DDC84.svg?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
  [![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)

  <p align="center">
    EventPulse is a feature-packed native Android application built with <b>Kotlin</b> and <b>Jetpack Compose</b>. It enables seamless event discovery, ticket purchasing with QR generation, event creation for organizers, and comprehensive platform moderation for administrators.
  </p>

</div>

---

## 📱 Application Screenshots

<div align="center">

### 🔐 1. Authentication & User Profile
*Secure login with Email/Password & Google Sign-In, multi-role registration, and user settings.*

<table>
  <tr>
    <td align="center" width="33%">
      <img src="Docs/login.png" width="240" alt="Login Screen" /><br/>
      <sub><b>Login Screen</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/signup.png" width="240" alt="Registration Screen" /><br/>
      <sub><b>Registration & Role Selection</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/profile.png" width="240" alt="User Profile Screen" /><br/>
      <sub><b>Profile & Settings</b></sub>
    </td>
  </tr>
</table>

<br/>

### 🎪 2. Event Discovery & Ticket Booking
*Explore upcoming events, filter by categories, view event maps, and complete ticket checkout.*

<table>
  <tr>
    <td align="center" width="33%">
      <img src="Docs/home.png" width="240" alt="Home Screen" /><br/>
      <sub><b>Home & Event Discovery</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/eventdetail.png" width="240" alt="Event Details Screen" /><br/>
      <sub><b>Event Details & Map</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/checkout.png" width="240" alt="Checkout Screen" /><br/>
      <sub><b>Payment & Ticket Checkout</b></sub>
    </td>
  </tr>
</table>

<br/>

### 🎟️ 3. Digital Tickets & QR Verification
*Access booked tickets offline with dynamically generated QR codes for check-in.*

<table>
  <tr>
    <td align="center" width="50%">
      <img src="Docs/ticket.png" width="240" alt="My Tickets Screen" /><br/>
      <sub><b>My Booked Tickets</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="Docs/QRcode.png" width="240" alt="QR Code Modal" /><br/>
      <sub><b>Digital Ticket QR Code</b></sub>
    </td>
  </tr>
</table>

<br/>

### 📊 4. Organizer & Administrator Management
*Organizers manage event listings and track sales; Administrators review approvals and govern users.*

<table>
  <tr>
    <td align="center" width="33%">
      <img src="Docs/orgDashboard.png" width="240" alt="Organizer Dashboard" /><br/>
      <sub><b>Organizer Dashboard</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/createEvent.png" width="240" alt="Create Event Screen" /><br/>
      <sub><b>Create Event & Uploader</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="Docs/admindashboard.png" width="240" alt="Admin Dashboard" /><br/>
      <sub><b>Administrator Dashboard</b></sub>
    </td>
  </tr>
</table>

</div>

---

## 🎥 Video Walkthrough Demo

Watch a complete walkthrough video of the EventPulse application workflow:

<div align="center">
  <video src="Docs/current_implemented_demo.mp4" controls width="80%"></video>
  <p>
    🎬 <i><a href="Docs/current_implemented_demo.mp4">Click here to watch or download the demo video directly (Docs/current_implemented_demo.mp4)</a></i>
  </p>
</div>

---

## ✨ Key Features

### 👤 For Attendees
- **Event Discovery:** Browse upcoming events, filter by category (*Music, Tech, Sports, Arts, Community*), and search by location or title.
- **Detailed Event Cards:** View venue location map previews, event pricing, dates, and organizer information.
- **Ticket Booking & Payment:** Select ticket quantities and complete checkout with simulated payment flows.
- **Digital Tickets & QR Codes:** Instant offline ticket generation featuring dynamic QR codes for event check-in.
- **Smart Reminders:** Automatic background notification reminders scheduled before event dates via WorkManager.
- **Personalized Profile:** Toggle themes (*Light / Dark Mode*), select language preferences (*English / Amharic*), and manage bookings.

### 🎪 For Event Organizers
- **Organizer Dashboard:** Track total events, ticket sales metrics, and total revenue summaries.
- **Event Management:** Create and update event listings with dates, capacity limits, pricing, and banner image hosting via ImgBB API.
- **QR Entry Verification:** Integrated camera QR scanner to scan and validate attendee entry tickets on-site.

### 🛡️ For Administrators
- **Admin Dashboard:** Platform-wide oversight and management statistics.
- **Event Moderation:** Review, approve, or reject pending organizer event submissions.
- **User Governance:** View all registered accounts, manage user roles, and enforce platform rules.

---

## 🔄 Application Architecture & Workflow

EventPulse employs modern **MVVM (Model-View-ViewModel)** architecture with declarative **Jetpack Compose** UI and real-time **Firebase** services:

```mermaid
graph TD
    A[User Launch] --> B{Firebase Auth Check}
    B -->|Unauthenticated| C[Login / Sign Up Screen]
    B -->|Authenticated| D[Query User Role from Firestore]
    
    D -->|Role: Attendee| E[Attendee Home Screen]
    D -->|Role: Organizer| F[Organizer Dashboard]
    D -->|Role: Admin| G[Admin Dashboard]

    E --> H[Search & Browse Events]
    H --> I[Event Details & Map]
    I --> J[Checkout & Payment]
    J --> K[Generate Ticket & QR Code]
    K --> L[WorkManager Reminder Scheduled]

    F --> M[Create / Edit Events]
    F --> N[Scan Attendee QR Codes]

    G --> O[Approve / Reject Pending Events]
    G --> P[User Role & System Management]
```

---

## 🛠️ Tech Stack & Libraries

| Category | Technology / Library | Description |
| :--- | :--- | :--- |
| **Language** | Kotlin 1.9 | Modern, idiomatic Android development |
| **UI Toolkit** | Jetpack Compose & Material 3 | Declarative UI, dynamic theming, and responsive components |
| **Navigation** | Navigation Compose | Type-safe in-app navigation and deep linking |
| **State & Async** | ViewModel, StateFlow, Coroutines | Reactive state management and asynchronous operations |
| **Authentication** | Firebase Auth | Email/Password and Google Sign-In support |
| **Database** | Cloud Firestore | Real-time NoSQL database for events, users, and tickets |
| **Local Storage** | Room Database | Local caching of ticket summaries and user preferences |
| **Background Tasks**| WorkManager | Reliable background scheduling for event reminders |
| **Networking & Media**| OkHttp3 & ImgBB API | Image upload and REST API communication |
| **Utilities** | ZXing (Zebra Crossing) | QR code generation and barcode scanning |

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio:** Jellyfish | Ladybug or newer
- **Android SDK:** Version 35 (Target SDK 35, Min SDK 24)
- **JDK:** Java 17
- **Firebase Project:** Configured with Auth & Firestore enabled

### Firebase Setup
1. Create a Firebase Project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android App with package name `com.org.debrebirhan.eventpulse`.
3. Download `google-services.json` and place it in the `app/` directory.
4. Enable **Email/Password** and **Google** sign-in methods under **Authentication**.
5. Enable **Cloud Firestore** database.
6. Deploy the security rules using [`firestore.rules`](./firestore.rules):

#### Deploying Security Rules via Firebase CLI
```bash
firebase login
firebase deploy --only firestore:rules
```

---

## 💻 Building and Running

### Build Debug APK
```bash
# Clone the repository
git clone https://github.com/your-username/EventPulse.git
cd EventPulse

# Build the debug APK
./gradlew assembleDebug
```

### Run Unit Tests
```bash
./gradlew test
```

---

## 📁 Project Structure

```text
EventPulse/
├── firestore.rules               # Production Firestore Security Rules
├── Docs/                         # App Screenshots & Video Demo
└── app/src/main/java/com/org/debrebirhan/eventpulse/
    ├── data/                     # Data Repositories, Models & Preferences
    │   ├── local/                # Room Database Entities & DAOs
    │   └── ...                   # Auth, Event, and Payment Repositories
    ├── navigation/               # Bottom Navigation items & Routing
    ├── notification/             # WorkManager Reminders & Notification Helper
    ├── ui/                       # Jetpack Compose Screens & Components
    │   ├── components/           # Shared UI Cards, Maps, & Buttons
    │   └── theme/                # Material 3 Color Schemes & Typography
    └── viewmodel/                # AuthViewModel, EventViewModel, AdminViewModel
```

---

## 💳 Payment Status Note

The checkout screen currently presents payment options (including Chapa & Mobile Money integration UI) and executes a simulated checkout flow to confirm ticket bookings and persist records to Firestore.

---

<div align="center">
  <sub>Built with ❤️ by Group 9 for Debre Birhan University Mobile Application Engineering</sub>
</div>
