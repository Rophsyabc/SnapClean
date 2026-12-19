# 14-Day Google Play Closed Testing Playbook

For personal developer accounts created after November 2023, Google Play requires at least **12 to 20 testers** opted into your Closed Testing track for **14 consecutive days** before production access is granted.

---

### Step 1: Set Up Closed Testing Track in Play Console
1. Navigate to **Google Play Console → Testing → Closed testing**.
2. Click **Create track** (e.g., name it `Alpha Testers`).
3. Under **Testers**, select **Email lists** or create a Google Group (e.g., `snapclean-testers@googlegroups.com`).
4. Copy the **Join on Android** or **Join on the Web** opt-in URL.

---

### Step 2: Configure License Testing for Free In-App Purchases
1. Go to **Setup → License Testing**.
2. Add the Gmail addresses of your testers.
3. Under **License response**, set: `RESPOND_NORMALLY`.
4. This enables testers to test the Weekly, Annual, and Lifetime Paywall buttons for **₦0.00 / $0.00** without charging their credit cards.

---

### Step 3: Outreach Template for Reddit & Communities
Post this template to communities such as `r/AndroidClosedTesting`, Indie Hackers, or WhatsApp/Telegram developer groups:

```text
Subject: Need 14-Day Testers for SnapClean (Fast offline photo & WhatsApp storage cleaner) - Will Test Back!

Hey everyone! 👋
I built SnapClean, a lightweight 100% offline photo & WhatsApp cleaner built with Jetpack Compose.
I need 12-15 active testers for Google Play's 14-day requirement and will gladly test your app in return!

📲 Google Group / Opt-in Link:
[Insert Google Group Link or Play Store Closed Test Link]

App Highlights:
• Fast duplicate photo detection (offline dHash)
• WhatsApp & screenshot cleaner
• Swipe-to-clean deck

Please leave your app link in the comments and I will install and keep yours active every day for 14+ days. Thank you!
```

---

### Step 4: Maintaining Tester Engagement (14-Day Rule)
* Keep testers active by having them open the app at least once every 2–3 days.
* Test all user journeys:
  * Initial scan & permission prompt
  * Swipe-to-clean 10 photos
  * Paywall display & test purchase
  * Rewarded video ad trigger (+25 bonus cleanups)
  * In-App Review trigger after cleanup
* Release at least 1 minor update (e.g. version `1.0.1`) during the 14-day period to show active development.
