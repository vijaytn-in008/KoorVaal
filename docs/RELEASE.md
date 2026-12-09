# KoorVaal Release & Update Guide

## 1. Interactive Guide Option Standard (Required for Every Update)
Every KoorVaal release must maintain a clear, low-friction **Guide Option** for both new and returning users:

1. **New Users (Clean Install / First Launch):**
   - **5-Step Hands-On Setup (`ForgeBotGuideDialog`):**
     1. **Name First:** Capture the user's name for personalized reminders, nudges, and celebrations.
     2. **Profession, Current Focus & Goal:** Capture what they do, what they are working on, and their primary goal.
     3. **Guided Hand Settings Activation:** Use animated pointing-hand guidance with exact Android tap-by-tap instructions for Notifications, Usage Access, Display Over Other Apps, and Battery Unrestricted.
     4. **Top Distraction 2-Minute Block:** Surface their most-used/frequent apps and let them block 1+ app for just 2 minutes.
     5. **First 2-Minute Win + Reward:** Create a 2-minute Time-Block, launch the 2-minute Focus Session, and deliver an immediate completion reward.

2. **Existing Users (App Update / Guide Button):**
   - **What's New & In-App Feature Tour (`FeatureGuideTourDialog`):**
     - Automatically shown once after an app version upgrade (`CURRENT_GUIDE_VERSION`) without forcing existing users through new-user onboarding again.
     - Always re-openable from the Home header Guide icon so users can learn each feature with direct **"Open / Try Now"** actions.

> [!IMPORTANT]
> **Mandatory Twice-Over Verification Rule:**
> After designing and completing any update, the **Guide option MUST be tested and walked through at least twice** before exporting the final release:
> 1. **Pass 1 (New User Flow):** Clean-install / reset preferences and walk through all 5 onboarding steps end-to-end, including turning ON each system setting and completing the 2-minute starter session + reward.
> 2. **Pass 2 (Existing User / Update Flow):** Upgrade over an existing install and verify the What's New / Feature Guide tour triggers cleanly and every interactive button navigates to the right screen.

---

## 2. Release Build Checklist (`v1.3.0` / `versionCode 6`)
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run unit tests & build signed release APK:
   ```bash
   ./gradlew testStandardDebugUnitTest assembleStandardRelease
   ```
3. Verify APK at `app/build/outputs/apk/standard/release/app-standard-release.apk`.
4. Complete all items in [COMPLETE_TEST_CHECKLIST.md](file:///home/vijay/Documents/Projects/FocusForge/docs/COMPLETE_TEST_CHECKLIST.md).
