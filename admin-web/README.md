# EventPulse Admin Portal (Next.js)

This is the web-based Administration Portal for the **EventPulse** platform, built with **Next.js 16**, **React 19**, **Tailwind CSS**, and **Firebase (Auth, Firestore, Storage)**.

---

## Features

- **Real-time System Overview Dashboard:** Live tracking of approved events, platform users, pending event requests, and organizer verification queue.
- **Event Approvals:** Review event submissions from organizers with full details, cover photos, and approve/reject controls.
- **Manage Users & Organizers:** Tabbed account management, organizer verification document previews, approval workflows, and user account deletion.
- **Manage All Events:** Inspect live approved events and delete invalid listings.
- **Role-Based Access Control:** Strict security enforcing administrator-only access (`role === 'admin'`).

---

## Step-by-Step Firebase Setup Guide

### Step 1: Open Firebase Console & Select Your Project
1. Open your browser and navigate to **[console.firebase.google.com](https://console.firebase.google.com/)**.
2. Sign in with the Google account that manages your **EventPulse** project.
3. Click on your **EventPulse** project card to open the dashboard.

### Step 2: Add a Web App to Your Firebase Project
1. In the left navigation menu, click the **Settings Gear icon (⚙️)** next to **Project Overview** (at the top left).
2. Select **Project settings**.
3. Scroll down to the bottom of the page to the **Your apps** section.
4. Click the **`</>` (Web)** icon to register a new web app.
5. Enter a nickname for your app (e.g. `EventPulse Admin Web`).
6. Click **Register app** *(you do not need to check Firebase Hosting for now)*.

### Step 3: Copy Your Firebase Config Credentials
1. Under the **Firebase SDK snippet** section, select the **Config** radio button.
2. You will see a code block containing your `firebaseConfig` object:

```javascript
const firebaseConfig = {
  apiKey: "AIzaSy...",
  authDomain: "your-project-id.firebaseapp.com",
  projectId: "your-project-id",
  storageBucket: "your-project-id.firebasestorage.app",
  messagingSenderId: "123456789012",
  appId: "1:123456789012:web:abc123def456"
};
```

### Step 4: Add the Credentials to `.env.local`
1. Open the [`admin-web/.env.local`](.env.local) file in your editor.
2. Replace the placeholder values with your actual values from Step 3:

```env
NEXT_PUBLIC_FIREBASE_API_KEY=AIzaSy...
NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=your-project-id.firebaseapp.com
NEXT_PUBLIC_FIREBASE_PROJECT_ID=your-project-id
NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET=your-project-id.firebasestorage.app
NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID=123456789012
NEXT_PUBLIC_FIREBASE_APP_ID=1:123456789012:web:abc123def456
```
3. Save the file.

### Step 5: Ensure Your Account Has Admin Privileges in Firestore
To ensure you can log into the Web Admin dashboard:
1. Go to **Firestore Database** in the left menu of the Firebase Console.
2. Open the **`users`** collection.
3. Find your user document (or create one using your user's UID from Firebase Authentication).
4. Make sure your document contains the field:
   - **Field:** `role` (string)
   - **Value:** `"admin"`

---

## Step 6: Launch & Test Your Admin Portal

1. Open your terminal in the IDE or PowerShell and run:
   ```bash
   cd admin-web
   npm run dev
   ```
2. Open your web browser to:
   ```text
   http://localhost:4000
   ```
3. Log in with your Admin email and password. You will be taken straight to your live **EventPulse Admin Dashboard**!
