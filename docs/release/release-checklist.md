# Release checklist

Everything the code needs is in place. These steps need **your** accounts, keys and
judgement. Work top to bottom; most items only happen once.

## 1. Accounts (once)
- [ ] **Google Play Console** developer account ($25 one-off). Note: new *personal*
      accounts must run a **closed test with at least 12 testers for 14 days** before they
      can publish to production. Organisation accounts skip this.
- [ ] **AdMob** account, linked to the Play app once it exists.
- [ ] Payments profile in Play Console (needed to sell Premium).

## 2. Content
- [ ] Review the drafted clues: open `content/review/*.md`, fix anything wrong in
      `content/clues/bank.jsonl`, and set `"reviewed": true` on checked clues.
- [ ] Generate puzzles to cover at least the first month after launch
      (see `docs/puzzle-pipeline.md`); `assemble` without `--allow-unreviewed` for release.
- [ ] `./gradlew :tools:generator:run --args="validate"` passes.
- [ ] Host the feed (`publish`), set `crossword.feedUrl`, and keep publishing ahead of time.
      Without a feed, the app only has the puzzles bundled at build time.

## 3. Keys and IDs (keep these out of git: use `~/.gradle/gradle.properties`)
- [ ] Create the **upload key**:
      `keytool -genkeypair -v -keystore ../keys/crossworddaily-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`
      Back it up somewhere safe. Use **Play App Signing** (default), so Google holds the
      app signing key and a lost upload key can be reset.
- [ ] Copy `keystore.properties.example` to `keystore.properties` and fill it in.
- [ ] AdMob: create the app and three ad units (adaptive banner, interstitial, rewarded),
      then set in `~/.gradle/gradle.properties`:
      ```
      crossword.admob.appId=ca-app-pub-XXXXXXXX~YYYYYYYY
      crossword.admob.banner=ca-app-pub-XXXXXXXX/1111111111
      crossword.admob.interstitial=ca-app-pub-XXXXXXXX/2222222222
      crossword.admob.rewarded=ca-app-pub-XXXXXXXX/3333333333
      crossword.privacyPolicyUrl=https://…/privacy
      crossword.feedUrl=https://…/crossword-feed
      ```
      Until then, Google's **test** IDs are used. Never click your own live ads.
- [ ] AdMob › Privacy & messaging: create a **GDPR message** (and US state message if
      targeting the US). The app already shows it via UMP and offers "Ad privacy choices".
- [ ] Host the `app-ads.txt` file on your developer website (AdMob shows its content).

## 4. Play Console setup
- [ ] Create the app: name "Crossword Daily", default language, Game, Free.
- [ ] Monetize › In-app products: create **`remove_ads`** (one-time, set price), activate it.
      The id must match `BillingManager.PRODUCT_ID`.
- [ ] App content: privacy policy URL, ads = yes, advertising ID declaration, data safety
      (`docs/release/data-safety.md`), content rating, target audience, news app = no.
- [ ] Store listing (`docs/release/store-listing.md`), screenshots and feature graphic.
- [ ] Licence testers (Settings › License testing) so you can test purchases without paying.

## 5. Build and test the release
- [ ] Bump `versionCode` (must increase every upload) and `versionName` in `app/build.gradle.kts`.
- [ ] `./gradlew test lint :app:bundleRelease`; bundle: `app/build/outputs/bundle/release/app-release.aab`.
- [ ] Upload to **Internal testing** first. Install from the Play link on a real phone and
      go through `docs/release/test-plan.md` (purchase, restore, consent, ads, reminders).
- [ ] Closed testing (12 testers × 14 days for new personal accounts), fix feedback.
- [ ] Production: staged rollout (e.g. 20%), watch Android vitals (crashes/ANRs).

## 6. After launch
- [ ] Keep the feed stocked weeks ahead; the app hides future-dated puzzles until their day.
- [ ] Watch AdMob policy centre and Play Console inbox.
- [ ] Consider adding crash reporting (e.g. Firebase Crashlytics); update the data safety
      form and privacy policy if you do.
