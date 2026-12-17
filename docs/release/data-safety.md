# Play Console answers: Data safety, ads, content rating

Based on the app as built (AdMob + UMP, Play Billing, no analytics, no account, no server
of our own). Re-check if you add SDKs (e.g. Firebase Analytics/Crashlytics).

## Data safety form

**Does your app collect or share any of the required user data types?** Yes (via the
AdMob SDK).

| Data type | Collected | Shared | Purpose | Optional? |
|---|---|---|---|---|
| Device or other IDs (advertising ID) | Yes | Yes | Advertising or marketing; Analytics; Fraud prevention | Users can reset/delete the ad ID; ads are not optional in the free version |
| Approximate location (from IP) | Yes | Yes | Advertising or marketing; Analytics | Not optional |
| App interactions (ad interactions) | Yes | Yes | Advertising or marketing; Analytics | Not optional |
| Diagnostics (crash logs by AdMob SDK) | Yes | No | Analytics | Not optional |
| Purchase history | Yes (Google Play) | No | App functionality | — |

- **Is all user data encrypted in transit?** Yes.
- **Can users request data deletion?** Progress is stored on-device only (uninstalling deletes
  it). For ad data, point to Google's controls. Provide your contact email.

Google's guidance for AdMob answers: https://developers.google.com/admob/android/privacy/play-data-disclosure

## Ads declaration
**Contains ads:** Yes.

## Content rating (IARC questionnaire)
Category: Game › Puzzle. No violence, sexual content, profanity, drugs, gambling,
user-generated content or user-to-user communication. Shares location? No (ads use IP
coarse location, answer per Google's guidance). Digital purchases: Yes.
Expected rating: Everyone / PEGI 3.

## Target audience
13+ (or 18+) is simplest with personalised ads. Choosing under-13 audiences brings the
Families policy, which restricts ad SDK configuration.

## App access
No login; all features available without special access.

## Permissions
- `INTERNET`: puzzles and ads.
- `POST_NOTIFICATIONS`: optional daily reminder.
- `com.android.vending.BILLING` (from Play Billing): Premium purchase.
- `AD_ID` (from Google Mobile Ads): advertising ID. Declare "Yes, for advertising" in
  Play Console › App content › Advertising ID.
