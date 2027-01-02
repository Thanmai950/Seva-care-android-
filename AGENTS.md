# Notes for whoever changes this code

- The server decides every hospital rule. The app only shows and asks. Hide what a person may not do, but never rely on hiding.
- The sample hospital runs on QuickJS inside the app (`SampleTransport`), never on the phone’s WebView. `SampleTest` opens it.
- `shared/*.kt` and `app/src/sample/assets/hospital.js` are made in the backend repository (`npm run android:shared`, `npm run android:sample`). Do not edit them.
- A screen reads with `load("action", input)` and changes things with `doer().run(...)`. Every `load` runs again when the hospital's data changes.
- Money is whole paise, times are milliseconds, days are Indian calendar days. Use `core/Format.kt`.
- Text that patients, attenders or ward support see comes from `app.t("key")`, in four languages. Desk screens are in English. Labels match the website word for word.
- Colours, sizes and controls come from `ui/`. The look follows the hospital’s own drawings of 31 December: a pale canvas, white cards with a soft shadow, and one emerald card (`Ticket`, or `Page(deep = true)`) for the thing that matters most. Mint marks what is ready or can be started, coral and red mark what is late, urgent or owed; do not use them for decoration. Numbers at the head of a page are `Stats`. People are shown by their initials. Buttons and fields are 44 to 48 dp high. `FitPhone` shrinks sizes a little on phones that show things large, so do not make up for that in a screen. The menu of a phone has its own place under the page and never covers it.
- Only actions in `CAN_WAIT` may be saved without internet and sent later.
- Never commit a signing key, `keystore.properties` or a Firebase service account.
- After a change: `./gradlew :app:testDebugUnitTest :app:lintRelease`, with `BASE` set if a screen changed.
- Security that must stay: what is kept on the phone goes through `Vault`, real hospitals are opened only over HTTPS, no redirects are followed, staff screens stay out of screenshots (`Curtain`), and the app lock (`feature/shell/Safety.kt`) is asked before any page is drawn.
