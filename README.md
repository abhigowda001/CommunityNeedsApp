# CommunityNeedsApp 🌍

A community-driven Android application built with **Kotlin** and **Jetpack Compose** that helps connect people with local community resources and needs.

---

## 📱 About the App

CommunityNeedsApp is an Android application designed to bridge the gap between community members and the resources they need. Whether it's food, shelter, education, or other essential services, this app makes it easy to find and share community resources.

---

## ✨ Features

- 📋 Browse community needs and resources
- 🔍 Search for specific categories of help
- 📍 Location-aware resource discovery
- 📤 Share resources with the community
- 🔔 Notifications for nearby needs

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Build System | Gradle (KTS) |
| Min SDK | Android 8.0 (API 26) |
| Target SDK | Android 13 (API 33) |
| Version Control | Git + GitHub |

---

## 🚀 Getting Started

### Prerequisites

- Android Studio (latest stable)
- JDK 11 or higher
- Android SDK (API 26+)
- Git

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/abhigowda001/CommunityNeedsApp.git
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Select `File → Open`
   - Navigate to the cloned folder and open it

3. **Sync Gradle**
   - Android Studio will automatically prompt to sync
   - Click `Sync Now`

4. **Run the app**
   - Connect an Android device or start an emulator
   - Click the ▶️ Run button

---

## 📂 Project Structure

```
CommunityNeedsApp/
├── app/
│   ├── manifests/
│   │   └── AndroidManifest.xml
│   ├── kotlin+java/
│   │   └── com.example.communityneedsapp/
│   └── res/
│       ├── drawable/
│       ├── layout/
│       ├── mipmap/
│       └── values/
├── gradle/
├── build.gradle.kts
└── settings.gradle.kts
```

---

## 🔐 Permissions

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
```

---

## 🤝 Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a new branch (`git checkout -b feature/your-feature`)
3. Commit your changes (`git commit -m "Add your feature"`)
4. Push to the branch (`git push origin feature/your-feature`)
5. Open a Pull Request

---

## 👤 Author

**Abhi Gowda**
- GitHub: [@abhigowda001](https://github.com/abhigowda001)

---

## 📄 License

This project is open source and available under the [MIT License](LICENSE).

---

*Built with ❤️ for the community*
