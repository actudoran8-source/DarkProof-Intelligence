# Play Console Data safety form: DarkProof Intelligence

Where: Play Console > **Policy > App content > Data safety**. Answers are for the `play` flavor,
based on the data flows in `privacy-policy.md`. Prepared 2026-12-03 against Google's guidance at
https://support.google.com/googleplay/android-developer/answer/10787469 (re-read it before
submitting; the form wording changes).

## The rules these answers rest on

From Google's Data safety guidance (paraphrased, with the parts that decide this app's answers):

- **"Collect"** = transmitting data off the user's device, *whether to you or to a third-party
  server* (including via libraries). So data the app sends straight to DuckDuckGo, Hugging Face etc.
  counts as collected even though the developer never sees it.
- **On-device processing is out of scope**: data accessed and processed only on the device and never
  sent off it does not need to be disclosed. This covers the on-device model, device_info, calendar,
  clipboard, photos, conversations.
- **Ephemeral processing** (held in memory only for the real-time request) must still be entered in
  the form but is not shown on the listing. It can only be claimed when you know the recipient does
  not keep the data. We cannot vouch for third-party search providers, so the answers below say **not
  ephemeral**.
- **"Share"** = transfer to a third party. **Not sharing:** transfers to a *service provider* that
  processes data on your behalf (e.g. Google Forms storing reports for you), legal transfers, and
  transfers *based on a specific user-initiated action where the user reasonably expects the data to
  be shared*, or after a prominent in-app disclosure and consent. A web search the model decides to
  run is not a specific user action, so the conservative answer declares it as **shared**.
- **On-device transfer to another app counts as sharing**, unless user-initiated (the share sheet
  export of metrics is user-initiated, so it is not declared).
- **Optional** may be declared only when every user can use the app without that data being
  collected. All collection here is optional: tools can be switched off (master switch), reports are
  only sent on tap, the HF token and API keys are optional.
- **Encryption in transit** may be declared only if it applies to *all* user data the app transmits.
- **Deletion mechanism**: you may answer Yes if you offer a way to request deletion, *or* you delete
  or anonymize collected data automatically within 90 days.
- One global form per package, covering every version currently on Play.

## Section 1: Data collection and security

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **Yes** | Search queries, location (via queries), report content and custom-tool payloads leave the device. |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | `res/xml/network_security_config.xml` sets `cleartextTrafficPermitted="false"` for everything except 127.0.0.1/localhost (the app's own engine), and the native downloader only accepts `https://` URLs (`server/download_policy.cpp`). Keep it that way: the custom-tool JavaScript runtime and the SearXNG setting must stay HTTPS-only, or this answer must become **No**. |
| Do you provide a way for users to request that their data is deleted? | **Yes** | Requests via the contact channel in the privacy policy (GitHub issues, plus the email once added), and reports are deleted automatically within 90 days. Only valid if the 90-day deletion is actually done (see checklist). |
| Account creation (if asked: which account creation methods does your app support?) | **My app does not allow users to create an account** | No accounts. No account-deletion URL is needed. |
| (If asked) URL where users can request deletion of some or all data without deleting an account | https://actudoran8-source.github.io/DarkProof-Intelligence/privacy.html | The "Your rights" and "Contact" sections. |
| Independent security review (MASA) | **No** | Not done. |
| Families / children badge | Not applicable | Target audience 18+. |

## Section 2: Data types to select

Select exactly these. Everything not listed is **not** selected.

| Category | Data type | What it is in this app |
|---|---|---|
| Location | **Approximate location** | With get_location on, the model may put the place into a web search query (e.g. "weather in Bucharest"), which goes to the search provider. |
| Location | **Precise location** | get_location can read fine location if the user grants it, and the model could copy coordinates into a query. Declaring it also avoids a mismatch with the declared `ACCESS_FINE_LOCATION` permission. (If get_location is changed to give the model only a city-level place name, Precise can be dropped.) |
| Personal info | **User IDs** | The user's own Hugging Face token and Brave/Tavily API keys, sent only to the service that issued them. |
| Messages | **Other in-app messages** | The text of an AI answer the user reports (sent to the developer via the report form). |
| App activity | **In-app search history** | Web search queries the model writes (sent to DuckDuckGo/Wikipedia, Brave, Tavily or SearXNG) and model searches the user types (sent to Hugging Face). |
| App activity | **Other user-generated content** | Report reason and note; text the model passes to approved custom tools and their hosts. |

## Section 3: Data usage and handling, per data type

For every type: **"Is this data processed ephemerally?" No** and **"Is this data required or can
users choose?" Users can choose whether this data is collected (optional).**

| Data type | Collected / Shared | Purpose(s) of collection | Purpose(s) of sharing |
|---|---|---|---|
| Approximate location | Collected **and** Shared | App functionality | App functionality |
| Precise location | Collected **and** Shared | App functionality | App functionality |
| User IDs | Collected only | App functionality | (not shared: the user enters their own key for that specific service and the app sends it only there, a user-initiated transfer the user expects) |
| Other in-app messages | Collected only | Fraud prevention, security, and compliance | (not shared: Google Forms stores reports on the developer's behalf, i.e. a service provider) |
| In-app search history | Collected **and** Shared | App functionality | App functionality |
| Other user-generated content | Collected **and** Shared | App functionality; Fraud prevention, security, and compliance | App functionality |

What users will then see on the listing (roughly): *Data shared: Location, App activity. Data
collected: Location, Personal info, Messages, App activity. Data is encrypted in transit. You can
request that data be deleted.*

### Judgment calls (deliberately not declared)

- **Web page reading (web_fetch).** The site receives a request for its own page (IP, URL, user
  agent), like any browser visit. No party receives a list of sites visited, so this is not "Web
  browsing history"; Google also exempts users navigating the open web in a webview. Words from the
  conversation that end up in a URL are the same kind of data already declared under search history
  and user-generated content.
- **Network sharing.** Off by default; requests and answers go only between the user's phone and the
  user's own devices on the local network (key-protected). No developer or third party receives data.
- **Metrics CSV export.** On-device transfer to another app, but only through the share sheet when the
  user taps Share: a user-initiated transfer, so not sharing; nothing else transmits it.
- **device_info, calendar, clipboard, photos, conversations, models.** Processed only on the device.
  The privacy policy discloses that the model could copy anything it has seen into a search query;
  that residual path is covered by the search history / user-generated content declarations.
- **IP address.** Every connection reveals it, but neither the app nor the developer uses it to infer
  location or identify users, so it is not declared separately.
- **Update check.** If the Play build keeps the Updates button, it downloads a release file from
  GitHub; nothing about the user is sent beyond the request itself. (The checklist recommends removing
  it from the Play flavor.)

If you prefer the minimal reading, the user-initiated-transfer exception could be argued for search
queries too (the user switched web search on). The conservative answers above cost little: the
listing would show "Location" and "App activity" either way.

## Section 4: Other App content declarations that touch data

| Declaration | Answer |
|---|---|
| Ads | **No, my app does not contain ads** |
| Advertising ID | **No** (the app does not use it; the merged Play manifest has no `com.google.android.gms.permission.AD_ID`. Re-check after adding any library.) |
| Privacy policy URL | https://actudoran8-source.github.io/DarkProof-Intelligence/privacy.html |

## Section 5: Permissions declarations

Merged manifest of the `play` flavor (checked in `build/intermediates/merged_manifest/playDebug`):
INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC, POST_NOTIFICATIONS,
WAKE_LOCK, RECEIVE_BOOT_COMPLETED (from WorkManager). The location and calendar permissions are to be
added with those tools. `MANAGE_EXTERNAL_STORAGE` is only in the `dev` flavor and must never be in the
Play bundle (it would need the All files access declaration and would very likely be refused).

| Permission | Play Console declaration needed? | What to do |
|---|---|---|
| ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION | **No form** for foreground-only use (the Location permissions declaration is for `ACCESS_BACKGROUND_LOCATION`, which the app must not request). | Request at runtime only after the user switches the tool on. Because location can reach a search provider through a query, show a short in-app disclosure before the system prompt, e.g.: "The location tool gives your current location to the AI on this phone. If web search is on, the AI may include it in search queries sent to your search provider." Declared in Data safety above. |
| READ_CALENDAR | No form (not a restricted permission). | Runtime request after the user switches the tool on; brief disclosure that events stay on the phone and go only to the on-device model. |
| FOREGROUND_SERVICE_DATA_SYNC | **Yes: Foreground service permissions declaration** (App content), required for apps targeting Android 14+. | Select **Data sync**. Describe the two uses: (1) user-started model download (multi-GB, progress notification, user can cancel, stops when the download ends); (2) keeping the engine process alive while it generates an answer the user requested (notification shown, stops when generation ends). Provide a short video link (unlisted YouTube) showing the user starting a download and a generation, the notification, and the stop. Risk: dataSync is defined for data transfer/import/export/fetch/local file processing; reviewers may question use (2). Fallbacks: a `specialUse` service with a `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` explanation for inference, and/or user-initiated data transfer jobs for downloads. When targeting Android 15+, dataSync services are limited to 6 hours per 24 h; handle `Service.onTimeout()`. |
| POST_NOTIFICATIONS, WAKE_LOCK, RECEIVE_BOOT_COMPLETED, INTERNET, ACCESS_NETWORK_STATE | No | Normal/runtime permissions without a Play declaration. |
| Camera | n/a | Not requested; the system camera app is used. |
| QUERY_ALL_PACKAGES, SMS, Call log, Accessibility, exact alarms, full-screen intent | n/a | Not used; keep them out (each has its own declaration). |
