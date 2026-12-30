# Notes for whoever changes this code

- The server decides every hospital rule. The app only shows and asks. Hide what a person may not do, but never rely on hiding.
- The sample hospital runs on QuickJS inside the app (`SampleTransport`), never on the phone’s WebView. `SampleTest` opens it.
- `shared/*.kt` and `app/src/sample/assets/hospital.js` are made in the backend repository (`npm run android:shared`, `npm run android:sample`). Do not edit them.
- A screen reads with `load("action", input)` and changes things with `doer().run(...)`. Every `load` runs again when the hospital's data changes.
- Money is whole paise, times are milliseconds, days are Indian calendar days. Use `core/Format.kt`.
- Text that patients, attenders or ward support see comes from `app.t("key")`, in four languages. Desk screens are in English. Labels match the website word for word.
- Colours, sizes and controls come from `ui/`. A page has a dark green head with the one number or name that matters, a white sheet below it and rows on warm cards. Lime marks the main button and the next step, coral marks what is late or urgent; do not use either for decoration. People are shown by their initials. Anything that can be pressed is at least 48 dp high.
- Only actions in `CAN_WAIT` may be saved without internet and sent later.
- Never commit a signing key, `keystore.properties` or a Firebase service account.
- After a change: `./gradlew :app:testDebugUnitTest :app:lintRelease`, with `BASE` set if a screen changed.
