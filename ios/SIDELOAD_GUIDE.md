# Timetable Reminder (StudySync) — Native iOS ($0 Sideload Guide)

This directory contains the native SwiftUI iOS companion app, built automatically on GitHub Actions (`macos-latest`) into an unsigned `.ipa` so you pay **$0** (no paid Apple Developer account and no personal Mac required).

## Key Guarantees
1. **Zero 7-Day Re-Login:** Auth tokens (`access_token`, `refresh_token`, `user_id`) are saved inside the **iOS Keychain** (`kSecAttrAccessibleAfterFirstUnlock`), and your timetable, routines, and settings live in `Application Support`. When SideStore refreshes your app signature every few days, your login session stays active.
2. **Timetable Updates Without New IPAs:** Opening the app, live WebSockets (`timetable_versions` & `announcements`), and iOS `BGAppRefreshTask` automatically check Supabase for timetable edits, download updates, and rebuild your local notifications with no IPA reinstall.
3. **100% Free Apple ID Compatible:** Only uses 1 App ID and zero paid-only entitlements (`aps-environment`, iCloud, App Groups are intentionally omitted).
4. **Native Scheduled Alarms Within iOS Limits:** Schedules weekly repeating `UNCalendarNotificationTrigger` alerts with custom `.wav` sounds inside iOS's 64-notification ceiling.

---

## Step 1: Build Your Unsigned `.ipa` on GitHub (Free)
1. Push this repository to GitHub (Android Studio / Git).
2. On GitHub go to **Settings → Secrets and variables → Actions** and verify:
   - `SUPABASE_URL`
   - `SUPABASE_ANON_KEY`
3. Open **Actions → Build StudySync iOS IPA (Unsigned) → Run workflow** (or push changes under `ios/`).
4. Download **`StudySync-iOS-IPA`** from the workflow run artifacts and unzip `StudySync-unsigned.ipa` onto your iPhone Files app.

---

## Step 2: Install on iPhone with SideStore ($0)
1. Install **SideStore** + **StosVPN** (one-time ~10 minute setup on Windows/Mac using AltServer; after that, your PC is no longer needed).
2. Enable **StosVPN** on iPhone.
3. Open **SideStore → My Apps → + → `StudySync-unsigned.ipa`** and sign in with your free Apple ID.

---

## Step 3: Automate Weekly Renewal (No PC, Never Expires)
Because free Apple IDs sign apps for **7 days**, set an automatic iOS Shortcut so your app refreshes itself twice a week while charging overnight:
1. Open Apple **Shortcuts → Automation → + → Time of Day**.
2. Set e.g. **03:00 AM**, **Weekly** (pick e.g. **Sunday** and **Wednesday**), choose **Run Immediately**.
3. Add actions in order:
   - **Connect / Enable StosVPN** *(VPN action → Connect `StosVPN`)*
   - **Wait** `3 seconds`
   - **Refresh All Apps** *(SideStore action)*
4. Your timetable reminders, background sync, and login session continue seamlessly without touching a computer or expiring!
