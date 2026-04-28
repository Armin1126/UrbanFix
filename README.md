# 🏙️ UrbanFix

**UrbanFix** is a modern, community-driven civic technology platform that empowers citizens to report local infrastructure issues — potholes, garbage, water leaks, broken streetlights — directly to municipal authorities, helping build a better, safer city.

Built as a native Android application with a premium Material 3 design, UrbanFix provides a seamless suite of tools to capture, locate, and document municipal issues in real-time.

---

## ✨ Key Features

### 📋 Issue Reporting & Tracking
- **Smart Report Filing** — Select a category, describe the issue, snap photographic evidence, and submit with auto-detected GPS coordinates
- **Real-Time Issue Feed** — Live, instantly-updating dashboard powered by Firestore snapshot listeners showing recently resolved community issues
- **My Reports** — Personal history of all filed reports with status tracking (Reported → In Progress → Resolved)
- **Complaint Detail View** — Rich detail screen with hero image, status/category chips, location card, and full description

### 📍 Smart GPS Integration
- Integrated with Google Play Services `FusedLocationProviderClient` for precise location detection
- Automatic reverse geocoding via `Geocoder` to translate coordinates into readable street addresses
- GPS validation ensures location is confirmed before report submission

### 📸 Camera & Media
- Modern `ActivityResultLauncher` + `FileProvider` architecture for secure photo capture
- **uCrop** integration for profile photo cropping with circular mask and aspect ratio enforcement
- Cost-efficient media hosting via **ImgBB** REST API (OkHttp) — avoids heavy cloud storage costs

### 🔍 Live Search
- Instant-filtering search engine across all community reports
- Material 3 `SearchBar` + `SearchView` with real-time text filtering by title and category

### 👤 User Profile Management
- Comprehensive profile editor (name, DOB, phone, email, address)
- Profile photo upload with crop support and cloud hosting
- Date picker for DOB selection
- Profile data persistence via Firestore

### 🔐 Authentication
- **Email/Password** login and registration via Firebase Auth
- **Google Sign-In** with `GoogleSignInClient` and Firebase credential linking
- Password reset via email
- Session persistence — auto-login for returning users
- Secure logout with full session clearing

### 🎨 Premium UI/UX
- Material 3 Design System with custom teal/green brand palette
- Lottie loading animations for polished async feedback
- Custom bottom navigation bar with active state indicators
- Empty state placeholders for zero-data scenarios
- Smooth `NestedScrollView` content with elevated cards
- Custom vector iconography throughout

---

## 🛠️ Technology Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Java |
| **Min SDK** | Android 7.0 (API 24) |
| **Target SDK** | Android 14 (API 34) |
| **Build System** | Gradle 8.13.2 with AGP |
| **Backend** | Firebase (Authentication, Cloud Firestore) |
| **Auth Providers** | Email/Password, Google Sign-In |
| **Location** | Google Play Services Location (`FusedLocationProviderClient`) |
| **Networking** | OkHttp3 (ImgBB REST API) |
| **Image Loading** | Glide 4.16.0 |
| **Image Cropping** | uCrop 2.2.8 |
| **Animations** | Lottie 6.4.0 |
| **UI Framework** | Material Components 1.12.0 |
| **Architecture** | Activity-based MVC with async callbacks |

---

## 📁 Project Structure

```
app/src/main/
├── java/com/example/urbanfix/
│   ├── LoginActivity.java          # Auth screen (Email + Google Sign-In)
│   ├── RegisterActivity.java       # User registration
│   ├── HomeActivity.java           # Dashboard with live feed + search
│   ├── ReportIssueActivity.java    # File new reports with camera + GPS
│   ├── ComplaintDetailActivity.java # Rich detail view for a complaint
│   ├── MyReportsActivity.java      # User's personal report history
│   ├── ProfileActivity.java        # Profile editor with photo upload
│   ├── Complaint.java              # Firestore data model for complaints
│   ├── UserProfile.java            # Firestore data model for user profiles
│   ├── ComplaintAdapter.java       # RecyclerView adapter for complaint cards
│   └── SnackbarHelper.java         # Utility for styled Material 3 Snackbars
├── res/
│   ├── layout/                     # 8 XML layouts (activities + item template)
│   ├── drawable/                   # Custom vector icons + shape drawables
│   ├── values/                     # Colors, strings, themes, arrays
│   ├── raw/                        # Lottie animation JSON
│   └── xml/                        # FileProvider paths config
└── AndroidManifest.xml
```

---

## 🚀 Setup & Installation

### Prerequisites
- **Android Studio** (Hedgehog or newer recommended)
- **JDK 17**
- A physical device or emulator running Android 7.0+ (API 24+)

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/Armin1126/UrbanFix.git
   cd UrbanFix
   ```

2. **Configure Firebase**
   - Create a project in the [Firebase Console](https://console.firebase.google.com/)
   - Enable **Authentication** → Email/Password and Google providers
   - Enable **Cloud Firestore** database
   - Download `google-services.json` and place it in the `app/` directory
   - Update `default_web_client_id` in `res/values/strings.xml` with your Web Client ID

3. **Configure ImgBB (Image Hosting)**
   - Get a free API key from [ImgBB](https://api.imgbb.com/)
   - Update the `IMGBB_API_KEY` constant in:
     - `ReportIssueActivity.java`
     - `ProfileActivity.java`

4. **Build & Run**
   - Open the project in Android Studio
   - Sync Gradle files
   - Run on a device/emulator (API 24+)

---

## 📊 Firestore Data Model

### `complaints` Collection
| Field | Type | Description |
|-------|------|-------------|
| `title` | String | Auto-generated from category (e.g., "Pothole Issue") |
| `category` | String | Issue category (Pothole, Garbage, Water Leak, Street Light) |
| `description` | String | User-provided issue details |
| `status` | String | Current status (Reported / In Progress / Resolved) |
| `userId` | String | Firebase Auth UID of the reporter |
| `imageUrl` | String | ImgBB hosted image URL |
| `locationAddress` | String | Reverse-geocoded street address |
| `timestamp` | Long | Epoch milliseconds at time of report |

### `users` Collection
| Field | Type | Description |
|-------|------|-------------|
| `firstName` | String | User's first name |
| `lastName` | String | User's last name |
| `phone` | String | Phone number |
| `dob` | String | Date of birth |
| `country` | String | Country |
| `city` | String | City |
| `zipCode` | String | Postal/ZIP code |
| `address` | String | Street address |
| `profileImageUrl` | String | ImgBB hosted profile photo URL |

---

## 🔒 Permissions

| Permission | Purpose |
|-----------|---------|
| `INTERNET` | Firebase, ImgBB API calls, Glide image loading |
| `CAMERA` | Capturing photographic evidence for reports |
| `ACCESS_FINE_LOCATION` | GPS-based incident location detection |
| `ACCESS_COARSE_LOCATION` | Fallback location detection |
| `READ_MEDIA_IMAGES` | Photo gallery access (Android 13+) |

---

## 🤝 Author

Designed and developed by **Srivatsan**.

This project demonstrates modern Android development patterns including Firebase integration, Material 3 design, REST API consumption, hardware camera flows, and real-time data synchronization.
