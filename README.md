# SevaCare for Android

The phone and tablet app of SevaCare, a hospital ERP for everyone from patients and their attenders to doctors, nurses, every desk, the board and the chairman. Written in Kotlin with Jetpack Compose.

- Server: [Seva-care-backend-](https://github.com/Thanmai950/Seva-care-backend-) (Node, PostgreSQL)
- Website: [Seva-care-frontend-angular-](https://github.com/Thanmai950/Seva-care-frontend-angular-) (Angular)

## Get the app

GitHub builds it after every change. Download **SevaCare.apk** from the [trial release](https://github.com/Thanmai950/Seva-care-android-/releases/tag/trial) on an Android phone (Android 8 or newer) and open it. Android asks once to allow installing from your browser.

On first start, type your hospital's web address, or choose **Try the sample hospital**. The sample runs inside the phone with invented people, and starts fresh each time. To try the app with a server on your own computer, use its address on the same Wi-Fi, such as `http://192.168.1.5:4000`; only the trial app allows an address without https.

## Build it yourself

You need Java 21 and the Android SDK (Android Studio brings both).

```sh
./gradlew :app:assembleTrial        # app/build/outputs/apk/trial/app-trial.apk, with the sample hospital
./gradlew :app:testDebugUnitTest    # the app's rules
BASE=http://localhost:4000 ./gradlew :app:testDebugUnitTest   # also every screen, against a fresh demo server
./gradlew :app:lintRelease
```

`BASE` is a server started with `npm run demo` in the backend repository. Add `SHOTS=<folder>` to keep a picture of every screen.

## Make it for one hospital

1. Put the hospital's address in `gradle.properties` as `sevacare.server=https://care.example.in`. The app then opens straight to that hospital.
2. Make a signing key, copy `keystore.properties.example` to `keystore.properties` and fill it in. Keep the key safe and out of Git: without it you cannot update the app.
3. `./gradlew :app:bundleRelease` makes the file for Google Play. Phones must reach the server over HTTPS.

## Notifications

The app needs no Firebase file. The server hands it the Firebase settings after sign-in, so one app works with every hospital. In the Firebase console, add an Android app with the package name `com.sevacare.app` and give its app id to the server as `FIREBASE_ANDROID_APP_ID`. For the trial app, whose package name is `com.sevacare.app.trial`, use that name instead.

## How it is arranged

Everything is under `app/src/main/java/com/sevacare/app/`.

| Folder | What is in it |
| --- | --- |
| `core/` | Who is signed in, talking to the server, offline work, notifications, money and dates |
| `ui/` | Colours, type and the building blocks of every screen |
| `feature/` | The screens, one folder for each part of the hospital |
| `shared/` | Words in four languages, icons and names. Made by the server, not edited here |

After changing words, icons or rules in the server, run `npm run android:shared` and `npm run android:sample` there.
