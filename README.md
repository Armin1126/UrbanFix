# 🏙️ UrbanFix

**UrbanFix** is a modern, community-driven civic technology platform that empowers citizens to report local infrastructural issues—like potholes, broken streetlights, or road damage—directly to municipal authorities to help build a better, safer city. 

Designed with a premium native Android user experience, UrbanFix provides a seamless suite of tools to capture, locate, and document local municipal issues in real-time.

---

## ✨ Key Features

* **Real-Time Issue Feed:** Built on top of Firebase Firestore, the app features a live, instantly-updating feed separated into actionable "Issues Under Process" and historical "My Reports" (Resolved issues).
* **Live Search & Statistics:** An instant-filtering search engine and a live dynamic "Community Impact" counter that tracks platform-wide issue volume natively via Firestore Document Snapshots.
* **Smart GPS Integration:** Integrated with Google Play Services `FusedLocationProviderClient`, the app automatically polls precise coordinates and uses a `Geocoder` to reverse-translate raw latitude/longitude into formatted street addresses when a report is filed.
* **Native Hardware Camera Flow:** Replaces deprecated camera intents with Android's modern `ActivityResultLauncher` and `FileProvider` architectures to seamlessly (and securely) snap and load high-resolution photographs directly inside the app.
* **Cost-Efficient Media Hosting:** Avoids heavy Cloud Storage costs by integrating a standalone HTTP REST architecture (via `OkHttp`) to dispatch and host community photos on **ImgBB**, mapping returning URLs instantly back to the NoSQL database.
* **Modern Material UI:** Every pixel is tailored to match clean, modern material design paradigms, making use of `CoordinatorLayout`, bespoke vector iconography, polished empty-state placeholders, and dynamically elevated cards.
* **Secure Firebase Authentication:** Encrypted and stateful user management (Login, Registration, Session Persistence) using Firebase Auth.

---

## 🛠️ Technology Stack

* **Language:** Java
* **SDK:** Android API 34
* **Backend Platform:** Firebase (Authentication, Firestore)
* **Location Services:** Google Play Services Location (`play-services-location`)
* **Networking & HTTP:** OkHttp3
* **Image Rendering:** Glide (v4.16.0)
* **Architecture:** Activity-based MVC with Async Callback threading

---

## 🚀 Setup & Installation

To run this project locally:

1. Clone or download this repository.
2. Open the project in **Android Studio** (Giraffe or newer).
3. Connect your own Firebase environment:
   * Create a project in the [Firebase Console](https://console.firebase.google.com/).
   * Enable **Authentication** (Email/Password).
   * Enable **Firestore Database** in test mode or with authenticated rules.
   * Download your `google-services.json` file and place it in the `app/` directory.
4. Obtain an API Key from [ImgBB](https://api.imgbb.com/) and place it inside `ReportIssueActivity.java` where the `IMGBB_API_KEY` placeholder is assigned.
5. Sync the project with Gradle files.
6. Run the application on an emulator or a physical device targeting Android 7.0 (API 24) or higher.

---

## 📱 Screenshots

> *(Developer Note: Add screenshots of your Home Dashboard, Report Issue Screen, and Complaint Detail screen here to show off the beautiful UI!)*

---

## 🤝 Contribution & License
Designed and developed by **Srivatsan**. This project was created to demonstrate modern Android development patterns and seamless, highly responsive Firebase and Camera integrations.
