# SevaCare for Android

The phone and tablet app of SevaCare, a hospital ERP for everyone from patients and their attenders to doctors, nurses, every desk, the board and the chairman. Written in Kotlin with Jetpack Compose.

- Server: [Seva-care-backend-](https://github.com/Thanmai950/Seva-care-backend-) (Node, PostgreSQL)
- Website: [Seva-care-frontend-angular-](https://github.com/Thanmai950/Seva-care-frontend-angular-) (Angular)

## Get the app

GitHub builds it after every change. Download **SevaCare.apk** from the [trial release](https://github.com/Thanmai950/Seva-care-android-/releases/tag/trial) on an Android phone (Android 8 or newer) and open it. Android asks once to allow installing from your browser.

The trial app opens on the sign-in page of a sample hospital. To use your own, press **My hospital has its own address** there. The sample runs inside the phone with invented people, and starts fresh each time. To try the app with a server on your own computer, use its address on the same Wi-Fi, such as `http://192.168.1.5:4000`; only the trial app allows an address without https, and only on your own network.

## Sample logins

Everyone in the sample hospital is invented. Sign in with a number below and the OTP **123456**, or choose Password and use **Seva@123**. Both work only when the server runs as the sample hospital, never at a real one.

**Showing it to someone:** open your account and press **Switch person** to go on as another sample person without signing out. What was done so far stays, so one patient can be followed from desk to desk. **Start the sample again**, at the end of the same list, puts everything back.

| Who | Name | Mobile number |
| --- | --- | --- |
| Chairman | Raghunath Pai | 90000 00001 |
| Board member | Sudha Raman | 90000 00002 |
| Administrator | Imran Sheikh | 90000 00003 |
| Doctor, surgery | Dr Meera Nair | 90000 00004 |
| Nurse | Lakshmi Prasad | 90000 00005 |
| Front desk | Kavya Reddy | 90000 00006 |
| Billing desk | Joseph Mathew | 90000 00007 |
| Insurance desk | Neha Kulkarni | 90000 00008 |
| Pharmacy | Ravi Teja | 90000 00009 |
| Lab and blood bank | Anita Das | 90000 00010 |
| Ward support | Manju Gowda | 90000 00011 |
| Patient, admitted, with insurance | Suresh Kumar | 90000 00012 |
| Attender, health and bills | Divya Suresh | 90000 00013 |
| Attender, bills only | Arun Suresh | 90000 00014 |
| Patient, seeing a doctor today | Asha Menon | 90000 00015 |
| Doctor, general medicine | Dr Arjun Rao | 90000 00016 |
| Doctor, children | Dr Fathima Begum | 90000 00017 |
| Doctor, heart | Dr Vikram Shetty | 90000 00018 |
| Board member | Zubeda Merchant | 90000 00019 |
| Board member | Thomas Kurian | 90000 00020 |
| X-ray and scan room | Salim Pasha | 90000 00021 |
| Radiologist, signs X-ray and scan reports | Dr Kiran Joshi | 90000 00022 |
| Pathologist, signs blood reports | Dr Leela Thomas | 90000 00023 |
| Ambulance driver, free now | Basava Naik | 90000 00024 |
| Ambulance driver, out on a trip | Yogesh Kumar | 90000 00025 |
| Insurance company, sample of Star Health | Farida Contractor | 90000 00026 |
| Insurance company, sample of HDFC ERGO | Mohit Bansal | 90000 00027 |

The insurance companies carry real names so a demonstration feels familiar. They are not connected and decide nothing here, and no real money moves.

Any other number signs in as a new patient.

## Blood reports, X-rays and scans

A doctor orders a test. The lab or the ward takes the sample and types the values, and high, low and dangerous ones are marked while typing. The scan room gives a time, asks the safety questions and adds the pictures. A pathologist or radiologist signs the report, the doctor who asked is told at once when a value is dangerous, and the patient follows each step on the phone and reads the report in plain words. The full flow is described in the backend's README. The ranges are starting values for adults: each lab confirms its own under **Test ranges**.

## Ambulances and emergencies

**Emergency help** is on the first page, before signing in. It calls 108, which is an ordinary phone call and not a link, shows first aid and lists the nearest connected hospitals. Signed in, two presses send a request to the nearest one with a free ambulance. The front desk sends it, the driver has one screen with one big button, the emergency team sees who is coming and says where it waits, and the family follows every step. An ambulance can also be booked for a day and time. The full flow is in the backend's README.

The phone asks for its location only when someone presses **Use my location**, or when a driver starts a trip, and never reads it in the background. The sample hospital uses an invented place in Bengaluru.

## A health record since birth

Under Health, **Since birth** puts vaccines, visits, tests and papers from every hospital on one line. A patient can add old records, and share the record with a doctor elsewhere through a code that ends after 1 hour, 24 hours or 7 days. The patient can stop it at any time. The doctor opens it from the first screen of the app, or at `/record` on the hospital's website.

Hospitals that run SevaCare can also be connected. A patient gets a code at hospital B, types it under **Bring from a hospital** at hospital A, and B's visits, tests, vaccines and allergies are copied into their record at A. The date of birth must match, only connected hospitals can be asked, and B's patient sees who opened the record. In the sample hospital, two invented hospitals can be tried with the code 11111-11111.

## Security

- **Lock the app**, in the account, asks for the fingerprint or the phone's PIN when the app is opened again after a minute away.
- **Signed-in devices** lists every phone and computer where the account is open, and signs out any of them.
- While staff are signed in to a real hospital, screenshots and the list of recent apps show nothing. For a family, the list of recent apps shows nothing.
- The sign-in and everything kept for offline work are encrypted with a key in the phone's secure hardware, and never backed up. Photos taken in the app are deleted once sent.
- The app speaks only HTTPS, never follows a redirect to another server, opens payment pages in the phone's own browser, and lets no other app draw over it.

To report a problem, see [SECURITY.md](SECURITY.md).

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
