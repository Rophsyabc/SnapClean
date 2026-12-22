# Release & Monetization Guide for SnapClean

Follow this checklist to transition SnapClean from development test mode to live monetization on the Google Play Store.

---

### 1. Generate Your Release Keystore File
In your terminal, execute the following command to create a secure release keystore (replace password and alias with your secure credentials):

```powershell
keytool -genkey -v -keystore snapclean-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias snapclean -storepass YourSecurePassword123 -keypass YourSecurePassword123
```

> [!CAUTION]
> Back up `snapclean-release.jks` and your keystore passwords in a safe password manager or encrypted cloud drive. If you lose this keystore, Google Play will never allow you to release app updates!

---

### 2. Configure RevenueCat & Google Play Billing

#### In Google Play Console:
1. Navigate to **Monetize → Products → Subscriptions**:
   * Create Subscription ID: `snapclean_weekly_trial` (Add Base Plan: $2.99/week with a 3-Day Free Trial offer).
   * Create Subscription ID: `snapclean_annual_trial` (Add Base Plan: $14.99/year with a 3-Day Free Trial offer).
2. Navigate to **Monetize → Products → In-app products**:
   * Create Managed Product ID: `snapclean_lifetime` (Price: $19.99 one-time).

#### In RevenueCat Dashboard:
1. Go to **Project Settings → Public API Keys** and copy your Android API key.
2. In `app/src/main/java/com/Biyisam/snapclean/MainActivity.kt`, replace:
   ```kotlin
   apiKey = "goog_YOUR_REVENUECAT_PUBLIC_KEY"
   ```
   with your real public RevenueCat key.
3. In RevenueCat **Offerings → Default**:
   * Attach `snapclean_weekly_trial` to `$rc_weekly`
   * Attach `snapclean_annual_trial` to `$rc_annual`
   * Attach `snapclean_lifetime` to `$rc_lifetime`
4. Attach all three to an Entitlement named `pro`.

---

### 3. Replace Google AdMob Test IDs with Real Production IDs

1. In `app/src/main/AndroidManifest.xml`:
   Replace test app ID `ca-app-pub-3940256099942544~3347511713` with your real AdMob App ID:
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX" />
   ```

2. In `app/src/main/java/com/snapclean/app/ads/AdManager.kt`:
   Replace test ad unit IDs with your real AdMob Ad Unit IDs:
   ```kotlin
   private const val REWARDED_AD_UNIT_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"
   private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"
   ```

3. **Deploy `app-ads.txt`:**
   Add your authorized seller verification line from Google AdMob to the root of your website (e.g. `https://yourdomain.com/app-ads.txt`).

---

### 4. Enroll in Google Play's 15% Service Fee Tier
1. Open **Google Play Console → Settings → Developer account → Associated developer accounts**.
2. Opt into the **15% Service Fee Tier**.
3. This reduces Google Play’s transaction fee from 30% to **15% on your first $1,000,000 USD** in annual revenue.

---

### 5. Bank Account & Wire Transfer Payouts
* In Google Play Console → **Settings → Payments profile**:
  * Set up your disbursement bank account.
  * For international developers (e.g. Nigeria), you can link a USD domiciliary bank account (via SWIFT wire transfer) or a local NGN bank account depending on your Google Payments merchant setup.
  * Thresholds: Google disburse payouts monthly once earnings reach $100 minimum.

---

### 6. Build the Release Android App Bundle (.aab)
Run the following Gradle command to generate an optimized, obfuscated release bundle:

```powershell
.\gradlew.bat :app:bundleRelease
```
The output file will be generated at:
`app/build/outputs/bundle/release/app-release.aab`

Upload this `.aab` file to your Google Play Closed Testing track!
