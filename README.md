# Google Calendar Client (Android)

Native Kotlin + Jetpack Compose **Google Calendar client** built from the designs in [Calendar App-png](Calendar%20App-png) and governed by [.agent/rules/design.md](.agent/rules/design.md).

## Features
- **Google Calendar REST API v3 + Room Offline Cache**: Syncs `calendarList` and `events` (incremental `syncToken`, `RRULE` recurrence, `hangoutLink` Google Meet URLs, attendees & RSVP status, reminders).
- **Offline Preview & Importers**: Works immediately out of the box with pre-seeded demo calendars, `.ics` file import, and Android `CalendarContract` device calendar import.
- **Views**: `Welcome`, `Month` (optional Hijri dates & week numbers), `Week` timeline, `Day` timeline (concurrent overlap columns & current-time line), `Agenda`, `Search`, `New / Edit Event` (live conflict check), `Event Details`, and `Calendars & Display Settings` (Light / Dark / Auto).

## Building on GitHub Actions
This repository builds and runs unit tests in CI via [android.yml](.github/workflows/android.yml) (`gradle testDebugUnitTest assembleDebug`) and uploads `app-debug.apk` as a workflow artifact—no local Android SDK installation required.

## Connecting a Live Google Account (Optional Setup)
1. Open [Google Cloud Console](https://console.cloud.google.com/) and enable the **Google Calendar API**.
2. Under **APIs & Services -> Credentials**, create an **OAuth 2.0 Client ID** for **Android**:
   - Package name: `com.cal.app`
   - SHA-1 fingerprint: your debug or release keystore SHA-1.
3. Add your test Google account under **OAuth consent screen -> Test users** if the app is in Testing mode.
