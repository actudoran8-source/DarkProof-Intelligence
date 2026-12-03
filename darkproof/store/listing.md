# Google Play store listing: DarkProof Intelligence

Text for **Grow users > Store presence > Main store listing** (default language: English (United
States), en-US). Character counts were computed with Python `len()`; Play's limits are 30 / 80 / 4000.

Rules checked against Google's preview-asset and Metadata guidance
(https://support.google.com/googleplay/android-developer/answer/9866151): no emoji, symbols,
repeated punctuation or line breaks in the short description, a single-sentence short description
has no final period, no ranking or "best" claims, no capitalization for emphasis.

## App name (22/30)

```
DarkProof Intelligence
```

## Short description (79/80)

```
Open-source AI chat that runs on your phone, with optional web search and tools
```

## Full description (2644/4000)

```
DarkProof Intelligence runs large language models directly on your Android phone. Your conversations are processed on the device and stored only in the app's private storage. There is no account to create, no advertising, no analytics and no crash reporting, and the developer runs no servers.

How it works
• Download an open model from Hugging Face inside the app, then chat with it. Once a model is downloaded, chatting works without an internet connection.
• The engine is based on the open-source llama.cpp project and runs in its own process on your phone's processor.
• Attach a photo or take a picture to ask a vision-capable model about it. Images stay on your phone.

Optional tools
The model can use tools when you allow it. Each tool can be switched off in Settings, and one switch turns them all off.
• Web search: DuckDuckGo by default, with Wikipedia as a fallback, or Brave Search, Tavily or your own SearXNG server with your own key. The search query the model writes is sent to the provider you choose.
• Web pages: the model can open a public web page and read it.
• Device information: phone model, Android version, memory, storage, battery and more, for questions about your own phone.
• Location, calendar (read-only) and clipboard: off until you switch them on and grant the Android permission.
• Custom tools: the model can write small JavaScript tools or install them from the project's catalog. Each one needs your approval in a dialog that shows its code and the websites it may contact, and it runs in a sandbox with no access to your files, contacts or Android features.

Network sharing
If you want, other devices on your local network can use the engine on your phone, protected by an API key. It is off by default.

Open source
DarkProof Intelligence is open source under the Apache License 2.0. It is a fork of BigMoeOnEdge by Helldez. The full source code is on GitHub: https://github.com/actudoran8-source/DarkProof-Intelligence

Good to know
• Models are large, often several gigabytes. Bigger models need more memory and storage and answer more slowly, and speed depends on your phone.
• Requires Android 10 or newer on a 64-bit ARM phone.
• Generating text keeps the processor busy, so your phone can get warm and use more battery while it works.
• AI models can give wrong, outdated or offensive answers. Check important information and do not rely on answers for medical, legal or financial decisions. Use the Report button on any answer to tell the developer about harmful output.
• The app is intended for adults.

Privacy policy: https://actudoran8-source.github.io/DarkProof-Intelligence/privacy.html
```

Notes on the full description:

- Every feature claim matches the privacy policy (`privacy-policy.md`). If a feature is dropped from
  the Play build (for example a tool), remove it here too.
- "Requires Android 10 or newer on a 64-bit ARM phone" reflects `minSdk 29` and the `arm64-v8a`-only
  native libraries in the current build; update it if either changes.
- The privacy-policy URL at the end is optional in the text (Play links it separately), but harmless.

## Category and tags

- **App or game:** App
- **Category (suggested):** Productivity. Alternative: Tools. Do not pick a game category, even though
  the manifest sets `android:appCategory="game"` (that attribute is a CPU-performance setting for
  vendor layers, not a store category; be ready to explain it if review asks).
- **Tags (Store settings > Tags, up to 5, choose the nearest ones Play offers):** AI assistant /
  chatbot, Productivity, Privacy, Offline, Tools. Play only allows tags from its own list, so pick
  the closest available entries.

## Contact details and links (Store settings)

- **Email:** required by Play; still to be added (see `release-checklist.md`).
- **Website:** https://actudoran8-source.github.io/DarkProof-Intelligence/
- **Privacy policy:** https://actudoran8-source.github.io/DarkProof-Intelligence/privacy.html
  (entered under Policy > App content > Privacy policy).

## Graphics (prepared separately)

- App icon: 512 x 512 px, 32-bit PNG with alpha, max 1024 KB.
- Feature graphic: 1024 x 500 px, JPEG or 24-bit PNG (no alpha). Do not repeat the icon prominently.
- Phone screenshots: 2 to 8, JPEG or 24-bit PNG (no alpha), each side 320 to 3840 px, long side at
  most 2.3x the short side. To be eligible for recommendations: at least 4 screenshots, 9:16 portrait
  at 1080 x 1920 px or more. Suggested shots: a chat answering on-device, the model picker/download
  screen, Settings > Tools with the switches, a web-search answer showing the tool call, the custom
  tool approval dialog, the Report dialog.
- If any graphic was made or edited with an AI image tool, tick the AI-generated content label when
  uploading it (https://support.google.com/googleplay/android-developer/answer/17262077).
