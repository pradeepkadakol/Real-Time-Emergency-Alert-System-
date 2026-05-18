# SOS-Alert-System

An Android application designed to provide immediate assistance during emergencies. The app allows users to register emergency contacts and send SOS alerts with their real-time location.

## 🚀 Features

- **User Registration**: Simple onboarding to set up user profile and emergency contacts.
- **One-Tap SOS**: Send emergency alerts to all saved contacts instantly.
- **Real-time Location Sharing**: Automatically includes the user's GPS coordinates in the emergency message.
- **Nearby Services**: Quickly find and contact nearby emergency services like police stations and hospitals.
- **Emergency Dashboard**: A centralized hub for quick access to all emergency features.

## 🛠 Tech Stack

The application is structured into Frontend and "Local Backend" components using modern Android development tools:

### 🎨 Frontend
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Modern declarative UI toolkit)
- **Design System**: Material Design 3 (Material3)
- **Navigation**: State-driven navigation for seamless transitions between Registration, Dashboard, and Profile.
- **Icons**: [Material Icons Extended](https://developer.android.com/jetpack/compose/components/icon) for a rich visual experience.

### ⚙️ Backend & Logic (Local)
- **Language**: [Kotlin](https://kotlinlang.org/) (Coroutines for asynchronous tasks)
- **Storage**: SharedPreferences (Encapsulated local data storage for user profiles and contacts)
- **Location Services**: [Google Play Services Location](https://developers.google.com/android/guides/setup) (Real-time GPS tracking and geofencing)
- **Communication**: Android SMS Manager (Direct hardware integration for emergency alerts)
- **Architecture**: MVVM (Model-View-ViewModel) pattern for clean separation of concerns.

## 📦 Dependencies

- `androidx.compose:compose-bom`: 2026.02.01
- `androidx.activity:activity-compose`: 1.13.0
- `androidx.compose.material3:material3`
- `androidx.compose.material:material-icons-extended`
- `com.google.android.gms:play-services-location`: 21.3.0
- `androidx.core:core-ktx`: 1.18.0
- `androidx.lifecycle:lifecycle-runtime-ktx`: 2.10.0

## 🚦 Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/[your-username]/SOS-Alert-System.git
   ```
2. Open the project in Android Studio.
3. Build and run the app on an Android device or emulator.
4. Ensure location permissions are granted for full functionality.

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.
