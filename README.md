# MiniSocial Media App

An Android mini social media application built with **Java** and **Firebase** for the **Mobile App Development 2** final project.

## Features
- **Authentication:** Sign up, log in, persistent session, and log out using Firebase Authentication (Email/Password).
- **4-Tab Navigation:** Built with `TabLayout`, `ViewPager`, and `Fragments` (Home, Add Post, Chat, Profile).
- **Home & Add Post:** Publish and view text-only posts in real time using Cloud Firestore and `RecyclerView`.
- **Real-Time Chat:** Send and receive instant messages using Firebase Realtime Database with distinct bubbles for sent and received messages.
- **Profile Management:** Display and update user name, bio, and profile photo, plus a clear Logout button.

## Firebase Services Used
- **Firebase Authentication:** User registration, sign-in, session persistence, and sign-out.
- **Cloud Firestore:** Stores text posts (`posts` collection) and user profile details (`users` collection).
- **Firebase Realtime Database:** Stores and synchronizes real-time chat messages (`messages` node, region `europe-west1`).
- **Firebase Storage:** Dependency and upload helper (`uploadPhotoToFirebaseStorage` in `ProfileFragment.java`) are included in the project. *Note: Because Firebase Storage now requires the paid Blaze billing plan, profile photos are compressed and stored as Base64 strings inside Cloud Firestore so the feature works live without a billing card.*

## Setup Instructions
1. Clone or download this repository and open it in **Android Studio**.
2. Create a Firebase project and add an Android app with package name `com.example.minisocialmedia`.
3. Download `google-services.json` and place it inside the `app/` directory.
4. Enable **Authentication (Email/Password)**, **Cloud Firestore**, and **Realtime Database** in Firebase Console.
5. Set Realtime Database rules to allow authenticated users (`auth != null`).
6. Sync Gradle and run the app on an emulator or Android device (API 24+).

## APK Release
- Download the working APK here: [MiniSocialMedia APK v1.0](https://github.com/najwaalbayoouk/MiniSocialMedia/releases/tag/v1.0)

## Demo Video
- Video link (8–10 minutes): `[Add your Google Drive or YouTube Unlisted link here]`
