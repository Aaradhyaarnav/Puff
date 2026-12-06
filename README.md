# Puff ☁️🎮 – the reel-counting cloud

A tiny cloud with a gaming headset sits at the top of your screen while you watch
Instagram Reels, YouTube Shorts, Snapchat Spotlight, Moj, Josh, ShareChat and more.

- Counts every reel you watch today (resets at midnight)
- Praises smart reels (study, coding, science, motivation…) 🧠
- Roasts timepass reels (memes, pranks, edits…) 🤡, with jokes picked for who you are:
  Student, Kid, Engineer, Gamer, Working pro, Just chilling
- Milestones at 10 / 25 / 50 / 75 / 100 reels
- Tracks minutes spent in reels, shows a 7-day chart
- Tap the pill for today's stats. Drag it to move it.
- 100% offline. No internet permission. Nothing leaves the phone.

## Get the APK – free, no PC software needed (GitHub)
1. Make a new **public or private repo** on github.com.
2. **Add file → Upload files** → drag in everything from this folder.
   (Hidden `.github` folder may not upload. If not: **Add file → Create new file**,
   name it `.github/workflows/build-apk.yml` and paste the content from this zip.)
3. Open the **Actions** tab → "Build Puff APK" runs by itself (about 4–6 min).
4. Open the finished run → download **Puff-apk** → unzip → `app-debug.apk`.
5. Copy to your phone and install (allow "Install unknown apps").

## Or build in Android Studio
Open this folder → wait for Gradle sync → press ▶ Run with your phone connected.

## Turn Puff on (one time)
1. Open Puff → **Wake up Puff** → find **Puff – Reel Counter** → turn on.
2. Android 13+ might say **Restricted setting**. Then: Puff's **App info → ⋮ (top right)
   → Allow restricted settings**, and try step 1 again.
3. Some phones (Xiaomi, Realme, Oppo, Vivo) kill background apps. In App info set
   **Battery → No restrictions / Allow background activity** for Puff.

## Change things
- Jokes: `Roaster.kt`
- What counts as "smart" or "timepass": word lists in `Classifier.kt`
- Apps and screen detection: `Apps.kt`
- If Instagram/YouTube update and Puff stops noticing Reels: switch off
  **Smart detect** in the app (it will count every swipe in those apps instead).

Package name: `com.eka.puff`
