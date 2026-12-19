# SnapClean: Photo & Media Saver 🚀
*The 100% Offline, Privacy-First Android Media Cleaner & Storage Optimizer*

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/Kotlin-2.0.21-purple.svg)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/Jetpack_Compose-Material3-blue.svg)](https://developer.android.com/jetpack/compose)
[![Target SDK](https://img.shields.io/badge/Target_SDK-35-orange.svg)](https://developer.android.com/)
[![Architecture](https://img.shields.io/badge/Offline_First-100%25_Private-brightgreen.svg)]()

---

## 📖 Overview
**SnapClean** is a native Android application designed specifically to solve the rampant storage bottleneck on Android smartphones (especially cluttered WhatsApp media folders, duplicate burst photos, and forgotten screenshots) without recurring cloud server costs ($0 backend architecture).

### Key Architectural Strengths:
* **Zero Server Infrastructure:** 100% on-device processing via Android's `MediaStore` API and 64-bit difference hashing (`dHash`).
* **Scoped Storage & Policy Compliant:** Operates on Android 11+ via `MediaStore.createDeleteRequest`, avoiding dangerous system permissions that cause Google Play review rejections.
* **Hybrid Monetization Engine:** Combines **RevenueCat** (Weekly Trial, Annual Trial, Lifetime Unlock) with **Google AdMob** (Rewarded Video Ads for bonus cleanups + smart-cooldown Interstitial Ads after batches) to monetize 100% of the user base.

---

## 🏗️ Project Architecture & Directory Map

```text
SnapClean/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml                  # Granular permissions & AdMob configuration
│   │   ├── java/com/snapclean/app/
│   │   │   ├── MainActivity.kt                  # App orchestration, permissions, In-App Review
│   │   │   ├── data/
│   │   │   │   ├── MediaItem.kt                 # Data model with URI, dHash, bucket metadata
│   │   │   │   ├── MediaScanner.kt              # Scans WhatsApp/Screenshots & calculates dHash
│   │   │   │   └── MediaDeleter.kt              # Android 11+ Scoped Storage system deletion helper
│   │   │   ├── billing/
│   │   │   │   └── BillingManager.kt            # RevenueCat SDK integration & daily free quota logic
│   │   │   ├── ads/
│   │   │   │   └── AdManager.kt                 # Unified Rewarded & Interstitial AdMob manager
│   │   │   └── ui/
│   │   │       ├── SwipeCleanScreen.kt          # Swipe-to-clean card deck with drag physics
│   │   │       ├── PaywallScreen.kt             # High-converting 3-tier paywall UI
│   │   │       └── theme/                       # Modern Material 3 typography, color & themes
│   │   └── res/                                 # Strings, adaptive icons, colors, extraction rules
│   ├── build.gradle.kts                         # App dependencies (Compose, RevenueCat, AdMob, Coil)
│   └── proguard-rules.pro                       # Production obfuscation and keep rules
├── build.gradle.kts                             # Root project build configuration
├── settings.gradle.kts                          # Repository management & module registry
├── gradlew.bat / gradlew                        # Gradle command line wrapper
├── PRIVACY_POLICY.md                            # Ready-to-publish Privacy Policy (required by Google)
├── TERMS_OF_USE.md                              # Legal Terms of Use
├── DATA_SAFETY_DECLARATION.md                   # Exact Google Play Console Data Safety answers
├── GOOGLE_PLAY_STORE_LISTING.md                 # Keyword-rich ASO title, short & long description
├── CLOSED_TESTING_GUIDE.md                      # 14-day Closed Testing playbook (12-20 testers)
└── RELEASE_AND_MONETIZATION_GUIDE.md            # Keystore generation, bank payouts, 15% tier setup
```

---

## ⚡ Quick Start for Developers

### Prerequisites:
1. **JDK 17 or 21**
2. **Android Studio Ladybug (2024.2+) or Meerkat**
3. **Android SDK Platform 35** and **Build-Tools 35.0.0**

### Opening in Android Studio:
1. Open Android Studio.
2. Select **Open** and select the `c:\Users\USER\Documents\SnapClean` folder.
3. Allow Gradle to sync dependencies.

### Running on a Connected Android Device or Emulator:
```powershell
.\gradlew.bat :app:installDebug
```

### Building the Production Release Bundle (.aab):
```powershell
.\gradlew.bat :app:bundleRelease
```
The output `.aab` file will be generated in `app/build/outputs/bundle/release/app-release.aab`.

---

## 🛡️ Privacy & Compliance Guarantees
* **No User Data Collected:** Photos and videos are never analyzed on external servers.
* **Non-Invasive Ads:** Interstitial ads respect a strict 3-minute cooldown and are 100% disabled for Pro subscribers.
* **Native System Dialogs:** All deletions require explicit confirmation via Android's native system dialog.
