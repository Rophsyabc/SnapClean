# Google Play Data Safety Form Answers for SnapClean

When completing the **App Content → Data Safety** section inside the Google Play Console, use these exact answers to guarantee compliance with Google Play review policies and match the RevenueCat + AdMob integration.

---

### Section 1: Data Collection & Security
* **Does your app collect or share any of the required user data types?**  
  👉 **Yes** *(Because RevenueCat and Google AdMob transmit purchase tokens and device ad IDs)*
* **Is all of the user data collected by your app encrypted in transit?**  
  👉 **Yes** *(All SDK communications use HTTPS / TLS 1.3)*
* **Do you provide a way for users to request that their data is deleted?**  
  👉 **No** *(Select: "Data is not collected in a way that identifies individual users; users can reset advertising IDs or uninstall the application.")*

---

### Section 2: Data Types Breakdown

#### ❌ Photos and Videos
* **Leave UNCHECKED.**  
  *Reason:* Google Play policies explicitly state that on-device processing where photos/videos never leave the user's phone does **not** constitute data collection.

---

#### ✅ Financial Info → Purchase History
* **Data collected?** Yes
* **Data shared?** No
* **Processed ephemerally?** No
* **Is this data required or optional?** Required *(For users who make in-app purchases)*
* **Purposes:**
  * ☑️ **App functionality** *(Verifying active Pro entitlements and restoring purchases across devices)*

---

#### ✅ Device or Other IDs → Device or Other IDs (Advertising ID)
* **Data collected?** Yes
* **Data shared?** Yes *(Shared with Google AdMob)*
* **Processed ephemerally?** No
* **Is this data required or optional?** Required *(For free-tier ad-supported users)*
* **Purposes:**
  * ☑️ **Advertising or marketing**
  * ☑️ **App functionality**
  * ☑️ **Analytics**

---

#### ✅ App Activity → App Interactions
* **Data collected?** Yes
* **Data shared?** Yes *(Shared with Google AdMob & RevenueCat)*
* **Processed ephemerally?** No
* **Is this data required or optional?** Required
* **Purposes:**
  * ☑️ **Advertising or marketing**
  * ☑️ **Analytics**
  * ☑️ **App functionality**

---

### Summary Checklist for Play Console
1. Declare your hosted Privacy Policy URL (e.g., hosted on GitHub Pages or Notion).
2. Set Target Audience to **Age 13 and above**.
3. In Ads Declaration, select: **"Yes, my app contains ads"** *(for AdMob)*.
4. Ensure target SDK is **35** (configured in `app/build.gradle.kts`).
