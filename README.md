# WygIPTV

Android TV IPTV player. The standalone repository starts from the WygIPTV release source at commit `e415ea3` in `wyglaf01/WygTV-AndroidTV`.

## Build

Open the repository in Android Studio with JDK 17, Android SDK 35 and Gradle 8.9, or run `gradle :app:assembleDebug` with those tools installed. On GitHub, the **Build WygIPTV APK** workflow runs on pushes to `main` and can also be started manually. Download the `wygiptv` artifact from a successful run.

The Android package ID is `com.wygtv.iptv`. To install over an existing copy, configure the original signing key and use a version code at least as high as the installed build. For stable signing, configure the repository secrets `WYGTV_KEYSTORE_B64` and `WYGTV_KEY_PASSWORD`. The workflow uses a temporary debug key if the signing secret is absent.

In-app update checks are disabled until a release URL accessible to TVs is configured. Signed-in GitHub users can retrieve APKs from Actions while this repository is private.
