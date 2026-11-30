# MyTVHome

A from-scratch, original Android TV launcher (package `com.mytvhome.launcher`)
inspired by the Apple tvOS home-screen style. This is a **separate project**
from any earlier GlassyLauncher work — new package name, new repo, no shared
files.

## What's implemented

| Spec section | Status |
|---|---|
| Home screen (clock, weather, profile selector, settings icon) | ✅ |
| Keep Watching shelf (real recent launches, empty state, no fake history) | ✅ |
| Applications grid + Move / Hide / Uninstall / App Info long-press menu | ✅ |
| More Apps (hidden apps surfaced back via Settings) | ✅ |
| Weather via Open-Meteo (no API key), manual city entry | ✅ |
| Night mode (glass/cinematic) + Classic mode (flat minimal), toggle in Settings | ✅ |
| Custom wallpaper from local storage | ✅ (static image; video backgrounds not included — see note below) |
| Settings screen (Appearance, Clock, Location, Wallpaper, Apps, Profiles, Now Playing, About, Reset), persisted with DataStore | ✅ |
| User profiles (add/rename/remove/select, separate Keep Watching per profile) | ✅ |
| Quick Controls (Sleep Timer, Picture Mode, TV Input, Bluetooth, Network, Screensaver) | ✅ with one caveat — see below |
| Now Playing (media session title/artist/playback) | ✅ structurally, requires one-time user permission grant — see below |
| D-pad navigation, visible focus ring, focus-scale animation | ✅ |
| Registers as HOME / LEANBACK_LAUNCHER | ✅ |

### Two honest limitations (not bugs — Android security boundaries)
- **Quick Controls**: no app — this one included — can force the TV to power
  off, force-switch HDMI input, or change picture mode directly; Android
  doesn't expose those as app-callable APIs on most TVs. Each control opens
  the relevant **system settings screen** instead, which is the standard,
  supported way an app can hand off to them. Sleep Timer is implemented for
  real as an in-app dim overlay (not a true display/power-off).
- **Now Playing**: reading another app's media session requires the user to
  grant **Notification Access** once (Settings → Now Playing access in this
  app). This is a Google-mandated permission screen, not something this code
  can skip.

### Not included
- Actual photographic wallpaper assets or video backgrounds (no bundled
  media) — the Night theme uses a drawn cinematic gradient instead, and you
  can set your own image via Settings → Wallpaper. Video wallpaper support
  would be a reasonable follow-up if you want it.
- Custom per-profile Keep Watching lists ARE separated by profile; profile
  photos/avatars are not included (initials/name only).

## ⚠️ This has not been compiled or run
I built this entirely as source code in a sandbox with no Android SDK and no
internet access, so I could not run `./gradlew assembleDebug` myself to
confirm it compiles clean. It's written carefully against the real Android/
Kotlin APIs, but treat the first build as a debugging pass — check Android
Studio's error panel and fix anything red before expecting an installable
APK.

## How to get an actual APK

### Option A — your GitHub Actions pipeline (fastest, matches what you already use)
1. Create a **new** GitHub repo (don't reuse the old GlassyLauncher one).
2. Upload everything in this folder, including the `.github/workflows/build.yml`
   file, to that repo (commit to `main`).
3. Go to the repo's **Actions** tab — the workflow runs automatically on
   push, or trigger it manually ("Run workflow").
4. When it finishes, grab `app-debug.apk` from either the **Artifacts**
   section of that run, or the repo's **Releases** tab.
5. Send that file to your TV the same way you've been doing (LocalSend, etc.)
   and install it.

### Option B — Android Studio locally
1. Install Android Studio, File → Open → this `MyTVHome` folder.
2. Let Gradle sync (needs internet the first time).
3. Build → Build Bundle(s)/APK(s) → Build APK(s).
4. Find it at `app/build/outputs/apk/debug/app-debug.apk`.

## Setting it as your home launcher
After installing: Settings → Apps → Default apps → Home app → **MyTVHome**.
Android will keep offering your original launcher as an option too, so you
can switch back any time.
