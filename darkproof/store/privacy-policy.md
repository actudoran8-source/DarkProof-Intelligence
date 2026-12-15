# Privacy Policy: DarkProof Intelligence

**Last updated: 2026-12-15**

This policy explains what happens to your information when you use DarkProof Intelligence
(the "app", Android package `com.darkproof.intelligence`).

## Who we are

The app is published by an individual developer based in Romania (European Union) who publishes
on GitHub as **actudoran8-source** ("we", "us"). For the small amount of personal data we receive
(see [Reports you send us](#reports-you-send-us)), we are the data controller.

DarkProof Intelligence is open source. It is a fork of
[BigMoeOnEdge](https://github.com/Helldez/BigMoeOnEdge) by Helldez, used under the Apache License 2.0.
The complete source code is public:
<https://github.com/actudoran8-source/DarkProof-Intelligence>.

## The short version

- The AI models run entirely on your phone. Your conversations, photos, settings and models are
  stored only in the app's private storage on your device.
- There are no accounts, no ads, no analytics, no crash reporting and no developer servers.
  We do not sell, rent or trade your data.
- The app connects to the internet only for features you use: downloading models from Hugging Face,
  the AI's web tools (search and reading web pages), custom tools you approve, and sending a report
  if you choose to.
- We receive nothing from you except reports about AI answers that you choose to send.

## Data that stays on your device

The app stores the following in its private storage on your phone:

- your conversations, including photos you attach or take for a vision-capable model;
- your settings, including which tools are switched on;
- the AI models you download;
- keys and addresses you enter: your Hugging Face token, your Brave Search or Tavily API key, the
  address of your SearXNG server, and the key that protects Network sharing;
- custom tools you have approved;
- performance measurements the engine records while it generates text.

None of this is sent to us. The AI engine runs in a separate process on the phone and talks to the
app only over the phone's internal loopback connection. The app is excluded from Android's cloud
backup, so this data is not copied to your Google account. To delete it, clear the app's storage
(Android Settings > Apps > DarkProof Intelligence > Storage > Clear storage) or uninstall the app.

## When information leaves your device

### Downloading models (Hugging Face)

When you search for or download a model, the app connects to Hugging Face (huggingface.co) and the
servers Hugging Face uses to deliver files. Hugging Face receives your search text, the names of the
files you request and your device's IP address, plus your Hugging Face access token if you entered
one. The token is stored on your device and is sent only to Hugging Face.

### Tools the AI can use

The AI can call "tools" to do things a language model cannot do on its own. Each tool can be switched
off in **Settings > Tools**, and a master switch turns all tools off. With all tools off, a
conversation never causes a network connection.

- **Web search** (`web_search`). Sends the search query the AI wrote to the search provider you
  chose. The AI writes the query from your conversation, so **it may contain words from your
  conversation**. The providers are:
  - DuckDuckGo (the default, no key needed; html.duckduckgo.com), with Wikipedia's search API
    (wikipedia.org) as a fallback;
  - Brave Search API or Tavily, with your own API key, which is sent to that provider;
  - your own SearXNG server, at the address you enter.

  The provider also sees your IP address, and its own privacy policy applies.
- **Reading web pages** (`web_fetch`). Downloads a public web page the AI chose, usually from search
  results. The website sees your IP address, the address of the page and a browser-like user agent
  (a standard description of a web browser). Requests to the phone itself or to devices on your local
  network are refused.
- **Device information** (`device_info`). Reads your phone's model, chip, Android version, memory,
  storage, battery, thermal state, network type, screen, language and local time. It is given only to
  the AI model on your phone.
- **Location** (`get_location`). Off until you switch it on and grant Android's location permission.
  The app reads your current location only while you are using it and only when the AI asks, and
  gives it only to the AI model on your phone. If web search is on, the AI may put your location into
  a search query (for example "weather in Bucharest"), which then goes to your search provider as
  described above.
- **Calendar** (`calendar_events`). Off until you switch it on and grant Android's calendar
  permission. Reads upcoming and past events, read-only, for the AI model on your phone. The app never
  changes your calendar.
- **Clipboard** (`read_clipboard`). Off until you switch it on. Reads the text on your clipboard when
  the AI asks, for the AI model on your phone.

**Please note:** anything the AI has seen in a conversation (your messages and the results of tools
such as location, calendar or clipboard) could be written by the AI into a web search query or a web
page address. If you do not want that, switch off the web tools, or all tools.

### Custom tools

The AI can write small JavaScript tools (`create_tool`), or install them from a web address or from
the project's tool catalog on GitHub (`install_tool`, `tool_catalog`). **No custom tool runs until
you approve it** in a dialog that shows its code and the internet hosts it may contact. Approved
tools run in a sandboxed JavaScript interpreter with no access to Android features, your files or
your contacts, and they can contact only the hosts you approved. A tool sends those hosts whatever the
AI passes to it, so approve only hosts you trust. Installing a tool downloads its code from the web
address you approved or from GitHub, which see your IP address.

### Network sharing

Off by default. If you switch it on, other devices on your local network that have the API key the
app shows you can use the AI engine on your phone. Their requests and the AI's answers travel over
your local network directly between those devices and your phone; they never go through us. Use it
only on networks you trust.

### Photos

You can attach photos or take a picture (through your phone's camera app) to show to a
vision-capable model. Photos stay on your device.

### Reports you send us

Every AI answer has a **Report** button, as Google Play requires for generative AI apps. If you
choose a reason, optionally add a note and tap **Send**, the app sends us:

- the reason you selected,
- your note, if you wrote one, and
- the text of the answer you reported.

Nothing is sent unless you tap Send. The app does not add your name, an account, device identifiers
or the rest of your conversation. Please do not write personal information in the note.

The report is submitted through an online form service that stores it for us (Google Forms, operated
by Google). Like any web service, it receives your IP address as part of the connection. We use
reports only to review problematic AI output and to make the app safer, for example in choosing which
models the app offers and how it instructs them. We delete reports no later than 90 days after we
receive them. We may keep anonymous counts, such as how many reports gave each reason.

Our legal bases under the EU General Data Protection Regulation (GDPR) are your consent, given by
tapping Send (Art. 6(1)(a)), and our legitimate interest in keeping the app safe and meeting Google
Play's rules for generative AI apps (Art. 6(1)(f)).

### Sharing performance metrics

On the metrics screen you can export the engine's performance measurements (for example the model
used, the settings of a run and its speed) as a CSV file and send it to an app you pick through
Android's share menu. This happens only when you tap Share, and the file goes to the app you pick,
not to us.

### Checking for updates

If your version of the app has an Updates button, tapping it downloads a small signed release file
from GitHub, which sees your IP address. The app never checks in the background.

## What we do not do

- No sign-in or accounts.
- No advertising and no advertising ID.
- No analytics, tracking or crash-reporting libraries.
- No developer servers: we never receive your conversations, prompts, photos, location, calendar,
  clipboard or files.
- No selling or sharing of personal data, and no profiling.

## Permissions

| Permission | Why the app uses it |
|---|---|
| Internet (`INTERNET`) | Model downloads, the web tools, custom tools and reports. The app also uses it to talk to its own engine on the phone. |
| Network state (`ACCESS_NETWORK_STATE`) | Shows the network type to the device-information tool, and the phone's local address when Network sharing is on. |
| Foreground service, data sync (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`) | Keeps the AI engine running, with a visible notification, while it generates an answer or downloads a model. |
| Notifications (`POST_NOTIFICATIONS`) | Shows that notification and download progress. |
| Keep awake (`WAKE_LOCK`) | Keeps the processor awake during a long answer or download. |
| Run at startup (`RECEIVE_BOOT_COMPLETED`) | Added by Android's WorkManager library, which the app uses for model downloads, so unfinished download work can be rescheduled after a restart. |
| Location (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`), optional | Only for the location tool, only after you switch it on, and only while you use the app. You can grant approximate location only. |
| Calendar (`READ_CALENDAR`), optional | Only for the calendar tool, after you switch it on. Read-only. |

The app does not request the camera permission: taking a picture uses your phone's camera app.

## AI-generated content

The AI models run on your phone and generate text automatically. The models the app offers are
standard open models, not "uncensored" variants, but any language model can produce answers that are
wrong, out of date, biased or offensive. Do not rely on answers for medical, legal, financial or
safety decisions. Please use the Report button to tell us about harmful output.

## Children

The app is intended for adults (18+). It is not directed at children under 13, and we do not
knowingly collect personal information from children. If you believe a child has sent us a report
containing personal information, contact us and we will delete it.

## This website

The website <https://darkproof.ai> is a set of static pages. It sets no cookies and loads no
analytics, advertising, fonts or scripts from anyone else. It is delivered by Cloudflare, which
receives your IP address and the usual technical details of each request (such as your browser's
user agent) in order to deliver the pages and protect the site against attacks; Cloudflare's privacy
policy applies: <https://www.cloudflare.com/privacypolicy/>. We do not use these details to identify or
profile visitors. Download links lead to GitHub, which sees your IP address when you download.

## Third-party services

These services are contacted only when you use the related feature. They act independently under
their own privacy policies, and some may process data outside the European Union (for example in the
United States) under their own safeguards.

- Hugging Face (model search and downloads): <https://huggingface.co/privacy>
- DuckDuckGo (web search, default): <https://duckduckgo.com/privacy>
- Wikipedia / Wikimedia Foundation (search fallback):
  <https://foundation.wikimedia.org/wiki/Policy:Privacy_policy>
- Brave Search API (if you choose it): <https://search.brave.com/help/privacy-policy>
- Tavily (if you choose it): <https://www.tavily.com/privacy>
- SearXNG (if you choose it): the server you enter, run by you or by whoever operates it
- GitHub (custom tool catalog, update check):
  <https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement>
- Google Forms (reports you send): <https://policies.google.com/privacy>
- Websites the AI reads and hosts you approve for custom tools: their own policies apply.

## Security

The app is configured to refuse unencrypted (plain HTTP) connections to anything other than its own
engine on the phone, so its internet connections use HTTPS. Data on your device is protected by
Android's app sandbox. Because your data stays on your phone, keeping your phone locked and up to
date also protects it.

## Your rights

Most of your data never reaches us, so you control it directly on your phone. For reports you have
sent us, the GDPR gives you the right to access, correct or delete them, to restrict or object to
their processing, to data portability, and to withdraw your consent at any time (this does not affect
processing that already happened). Because reports carry no name or identifier, we may need you to
tell us the text of the report so we can find it.

You also have the right to lodge a complaint with a data protection authority: in Romania, the
Autoritatea Națională de Supraveghere a Prelucrării Datelor cu Caracter Personal (ANSPDCP,
<https://www.dataprotection.ro/>), or the authority in the EU country where you live or work.

## Changes to this policy

If the app's data practices change, we will update this page and the "Last updated" date above, and
mention important changes in the app's release notes.

## Contact

For privacy questions or requests, open an issue at
<https://github.com/actudoran8-source/DarkProof-Intelligence/issues>. Issues are public, so do not
include personal information there; if your request needs it, say so in the issue and we will
arrange a private way to continue.
