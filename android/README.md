# وَذَكِّرْ Android shell

This Android wrapper keeps the existing GitHub Pages website and adds a native in-app Facebook WebView.

## Facebook browser prototype
- Facebook opens inside a separate Android WebView.
- The user enters their login details directly on Facebook.
- Android WebView cookies are retained on the device; the app does not read or store the password.
- The browser shares the app's WebView cookie store, so a later visit can remain signed in until Facebook expires or challenges the session.
- The JavaScript bridge is exposed only to the trusted Wazkr GitHub Pages origin, not to Facebook pages.

## Build
The GitHub Actions workflow at `.github/workflows/android-apk.yml` builds a debug APK and uploads it as an artifact named `wazkr-android-debug`.

Open the repository's Actions tab, select **Build Wazkr Android APK**, and choose **Run workflow**. Download the APK artifact from the completed run.

## Important limitations
This is the first browser prototype, not an automatic Facebook posting bot. It does not automate clicks, bypass Facebook verification, or transfer login cookies to Cloudflare. Background posting while the phone is off is not implemented. A future posting assistant must be tested carefully and should not store passwords or export session cookies.

Build workflow refreshed after Android SDK setup fix.

SDK package configuration updated.

Java compile fix applied; rebuild triggered.
