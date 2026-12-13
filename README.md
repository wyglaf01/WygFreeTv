# WygFreeTv

**Website, download and setup guide: https://wyglaf.com/wygfreetv/**

Android TV player (formerly called WygIPTV). The standalone repository starts from the old WygIPTV release source at commit `e415ea3` in `wyglaf01/WygTV-AndroidTV`.

## Build

Open the repository in Android Studio with JDK 17, Android SDK 35 and Gradle 8.9, or run `gradle :app:assembleDebug` with those tools installed. On GitHub, the **Build WygFreeTv APK** workflow runs on pushes to `main` and can also be started manually. Download the `wygfreetv` artifact from a successful run.

The Android package ID stays `com.wygtv.iptv` from the WygIPTV days, so new builds install over copies people already have. To install over an existing copy, configure the original signing key and use a version code at least as high as the installed build. For stable signing, configure the repository secrets `WYGTV_KEYSTORE_B64` and `WYGTV_KEY_PASSWORD`.

Releases carry the APK as `wygfreetv.apk` (and, for old links, also as `wygiptv.apk`) plus `version.json`. The in-app update check reads https://wyglaf.com/wygfreetv/version.json, which always serves the newest release's `version.json`; copies older than 1.0.146-42 still check the old WygIPTV guide page.
