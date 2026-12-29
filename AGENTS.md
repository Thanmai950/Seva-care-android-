# Notes for whoever changes this code

- The server decides every hospital rule. The app only shows and asks. Hide what a person may not do, but never rely on hiding.
- `shared/*.kt`, `app/src/sample/assets/hospital.js` and `faces.json` are made in the backend repository (`npm run android:shared`, `npm run android:sample`). Do not edit them.
- A screen reads with `load("action", input)` and changes things with `doer().run(...)`. Every `load` runs again when the hospital's data changes.
- Money is whole paise, times are milliseconds, days are Indian calendar days. Use `core/Format.kt`.
- Text that patients, attenders or ward support see comes from `app.t("key")`, in four languages. Desk screens are in English. Labels match the website word for word.
- Colours, sizes and controls come from `ui/`. The look is clear blue with white cards and Plus Jakarta Sans. Amber marks the next step; do not use it for decoration. Drawn faces are only for the invented people of the sample hospital; real people get their initials. Anything that can be pressed is at least 48 dp high.
- Only actions in `CAN_WAIT` may be saved without internet and sent later.
- Never commit a signing key, `keystore.properties` or a Firebase service account.
- After a change: `./gradlew :app:testDebugUnitTest :app:lintRelease`, with `BASE` set if a screen changed.
