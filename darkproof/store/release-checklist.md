# Google Play release checklist: DarkProof Intelligence

Ordered from account creation to production. Prepared 2026-12-03; every requirement marked
"verified" was checked on Google's pages that day. Companion files in this folder:
`privacy-policy.md`, `listing.md`, `data-safety.md`, `content-rating.md`.

## 0. Open items that need the human

- [ ] **Email: (to be added)**. A developer email is required for the Play account and is shown on
      the store listing; it is also the IARC contact and the private channel for GDPR requests. Once
      it exists, add it to the privacy policy's Contact section (it currently points only to GitHub
      issues) and republish the page.
- [ ] **Report form.** Create the form that receives AI-output reports (e.g. Google Forms) with three
      fields: reason, note, answer text. Turn off "Collect email addresses" and anything that requires
      sign-in. Put its HTTPS `formResponse` endpoint and field IDs into the app, send a test report from
      the phone, and confirm it arrives. If the service is not Google Forms, update the privacy policy
      ("Reports you send us", "Third-party services") and `data-safety.md`.
- [ ] **90-day deletion of reports.** The privacy policy and the Data safety "deletion" answer promise
      that reports are deleted within 90 days. Set a recurring reminder (or a script on the response
      sheet) and actually do it.
- [ ] Contact via GitHub issues: issues were disabled on the fork and were switched **on** on
      2026-12-03 so the policy's contact link works. Keep them on.

## 1. Developer account

- [ ] Create a **personal** Play Console account (https://play.google.com/console/signup) with a
      Google account of someone 18 or older; accept the Developer Distribution Agreement; pay the
      **US$25** one-time fee (no prepaid cards).
- [ ] Identity verification: legal name and address (from the linked Google payments profile); a
      government ID and a card in the same legal name may be requested. Verify contact email, contact
      phone and developer email by one-time code. Allow several days.
- [ ] Publicly shown for a personal account: legal name, country and developer email (full address
      only if you monetize, or if you declare as a trader).
- [ ] **Device verification**: personal accounts must confirm access to a real Android device with
      the Play Console mobile app before publishing.
- [ ] **Trader status declaration** (EEA/UK consumer law; due for all accounts by **1 Feb 2027**,
      Manage account > Account details > About you). A non-monetized hobby app is likely
      "non-trader"; a trader with a personal account must show phone number and address publicly. Decide
      honestly; get advice if unsure.
- [ ] Android developer verification (sideloading protection, from 30 Sep 2026 in some countries):
      Play registers most Play apps automatically; check Play Console for any prompt to register
      `com.darkproof.intelligence`, especially since APKs are also distributed outside Play.

## 2. Build the release (Play flavor)

- [ ] Application id **`com.darkproof.intelligence`** (permanent once uploaded). Ship the `play`
      flavor; the `dev` flavor (with `MANAGE_EXTERNAL_STORAGE`) must never be uploaded.
- [ ] **Target API: verified requirement.** Since **31 Aug 2026, new apps and app updates must target
      Android 16 (API level 36) or higher** (phone apps; extension requests possible to 1 Nov 2026,
      now past). Source: https://developer.android.com/google/play/requirements/target-sdk (page last
      updated 2026-10-28). `app/build.gradle` currently has `targetSdk 34` (compileSdk 36): raise it to
      **36** and retest:
  - edge-to-edge is enforced since target 35 and the opt-out is gone at 36;
  - predictive back is on by default at 36 (`onBackPressed` is not called);
  - on screens 600dp and wider, orientation/resizability restrictions are ignored at 36;
  - `dataSync` foreground services are limited to 6 h per 24 h since target 35; implement
    `Service.onTimeout()` and stop cleanly.
- [ ] **16 KB page size: verified requirement.** Apps targeting Android 15+ must support 16 KB pages on
      64-bit devices; from **1 Feb 2027** updates without it cannot be released
      (https://developer.android.com/guide/practices/page-sizes). `scripts/build-android.ps1` passes
      `-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON` (NDK r27c), and the staged `jniLibs/arm64-v8a/*.so`
      checked on 2026-12-03 all show `LOAD ... align 2**14` (16 KB). Re-check the final bundle:
      `llvm-objdump -p <lib>.so | grep LOAD` for every lib, and check for a 16 KB warning in
      Play Console / APK Analyzer. AGP is 8.13.2 (>= 8.5.1 handles zip alignment).
- [ ] Remove or hide the **Updates** button in the Play flavor: it reads upstream's release feed on
      GitHub and points to an APK page, while Play forbids apps updating themselves outside Play.
- [ ] Tools: Settings > Tools switches and master switch work; location and calendar tools are off by
      default, request their permission only when switched on, and show the short in-app disclosure
      from `data-safety.md` before the system prompt. Location stays foreground-only (never request
      `ACCESS_BACKGROUND_LOCATION`).
- [ ] Custom tools: approval dialog shows code and hosts; networking is HTTPS-only (the Data safety
      "encrypted in transit" answer depends on it).
- [ ] **Report AI output** button on every answer, working end-to-end (section 0).
- [ ] Default model catalog: standard models only; decide how the Play flavor handles user searches
      for "abliterated/uncensored" models (see `content-rating.md`); default system prompt with refusal
      guidance; a short red-team pass recorded.
- [ ] Brand: DarkProof icon/logo (not BigMoeOnEdge's); `LICENSE`, `THIRD_PARTY_LICENSES` and the
      change notice in `DARKPROOF.md` kept; open-source licenses viewable in the app.
- [ ] Bump `versionCode` for every upload.

## 3. App signing and the bundle

- [ ] Create an **upload key** (`keytool -genkeypair -v -keystore upload.jks -keyalg RSA -keysize 2048
      -validity 10000 -alias upload`); keep the keystore and `keystore.properties` out of git and back
      both up off this machine.
- [ ] Use **Play App Signing** (default for new apps): Google holds the app signing key, you sign
      uploads with the upload key. A lost upload key can be reset through Play support; a lost app
      signing key cannot, so do not opt out.
- [ ] Note: if APKs signed with your own release key are also distributed on GitHub, Play-installed
      and GitHub-installed copies will have different signatures and cannot update each other.
- [ ] Build the AAB: `./gradlew.bat bundlePlayRelease` (stripped native libs, `ndkVersion` set);
      check size and contents with bundletool / APK Analyzer.

## 4. Create the app in Play Console

- [ ] Create app: name "DarkProof Intelligence", default language English (United States), App,
      Free; accept the declarations (Developer Program Policies, US export laws).
- [ ] Free apps cannot later be changed to paid.

## 5. Store listing (Grow users > Store presence)

- [ ] Title, short and full description from `listing.md` (22/30, 79/80, 2644/4000 chars).
- [ ] App icon 512 x 512 px, 32-bit PNG with alpha, max 1024 KB.
- [ ] Feature graphic 1024 x 500 px, JPEG or 24-bit PNG (no alpha).
- [ ] Phone screenshots: 2 to 8, JPEG or 24-bit PNG (no alpha), sides 320 to 3840 px, long side at most
      2.3x the short; for recommendation eligibility at least 4 at 1080 x 1920 px (9:16).
- [ ] Tick the AI-generated label on any graphic made with AI tools.
- [ ] Category: Productivity (or Tools); tags; contact email (required); website
      https://actudoran8-source.github.io/DarkProof-Intelligence/

## 6. App content (Policy > App content)

- [ ] **Privacy policy URL:** https://actudoran8-source.github.io/DarkProof-Intelligence/privacy.html
- [ ] **App access:** all functionality is available without login. Give reviewers instructions:
      "On first start, open Models and download the default small model (needs Wi-Fi and free
      storage), then chat. Tools are in Settings > Tools; the Report button is under each answer."
- [ ] **Ads:** No, the app contains no ads.
- [ ] **Content rating:** IARC questionnaire per `content-rating.md`.
- [ ] **Target audience and content:** 18 and over only; not appealing to children.
- [ ] **Data safety:** per `data-safety.md`.
- [ ] **Advertising ID:** the app does not use it.
- [ ] **Government apps:** No.
- [ ] **Financial features:** "My app doesn't provide any financial features".
- [ ] **Health apps:** "My app doesn't provide any health features" (the declaration is required even
      then).
- [ ] **News apps:** No.
- [ ] **Foreground service permissions:** declare Data sync with descriptions and a demo video
      (`data-safety.md`, section 5).
- [ ] **Generative AI:** confirm the in-app Report feature is present and visible; if the Console
      shows an AI declaration, answer per `content-rating.md`.
- [ ] Trader status for the app (after the account-level declaration).
- [ ] Countries/regions: choose where to distribute (e.g. all). Check local rules for AI apps where
      you distribute. EU AI Act transparency duties for AI systems that interact with people (Art. 50)
      apply from 2 Aug 2026 under the original timeline; the app makes clear the user is talking to an
      AI, but check the current status (not legal advice).

## 7. Testing tracks

- [ ] (Optional, recommended) **Internal testing**: upload the AAB, install from Play on the POCO F8
      Ultra and one other phone, read the **pre-launch report**.
- [ ] **Closed testing: verified requirement for personal accounts created after 13 Nov 2023**: at
      least **12 testers opted in continuously for the last 14 days** when you apply for production
      (https://support.google.com/googleplay/android-developer/answer/14151465). Testers who opt out
      and back in restart their 14 days. Recruit 15 to 20 to keep a margin; use a Google Group or an
      email list; ask them to install, keep it installed, use the main features (download, chat, web
      search, tools, report) and send feedback.
- [ ] Ship fixes to the closed track during the test; keep a log of feedback and what changed (you
      must summarize it when applying).

## 8. Production access and launch

- [ ] Dashboard > **Apply for production**: answer the questions about the closed test, the feedback,
      and production readiness. Review usually takes days, up to about 7 or more.
- [ ] Create the production release with the latest AAB, release notes, a staged rollout (e.g. 20%),
      and optionally managed publishing to control the go-live moment.
- [ ] After approval, check the public listing: Data safety section, content rating, privacy link.

## 9. After launch

- [ ] Watch Android vitals (ANRs, crashes reported by Play itself), ratings and reviews.
- [ ] Read reports, act on them, delete them within 90 days.
- [ ] Update `privacy-policy.md`, the published page and the Data safety form whenever a data flow
      changes (new tool, new provider, new permission).
- [ ] Keep up with the yearly target-API deadline (usually 31 August) and Play policy emails.
- [ ] Keep the upload key and passwords backed up.
