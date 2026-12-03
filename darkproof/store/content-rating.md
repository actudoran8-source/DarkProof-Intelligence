# Content rating (IARC) and Generative AI notes: DarkProof Intelligence

Where: Play Console > **Policy > App content > Content rating** (IARC questionnaire) and
**Target audience and content**. Prepared 2026-12-03. Sources:

- Content ratings policy: https://support.google.com/googleplay/android-developer/answer/9898843
- How to complete the questionnaire: https://support.google.com/googleplay/android-developer/answer/9859655
- AI-Generated Content policy: https://support.google.com/googleplay/android-developer/answer/13985936
- Understanding the AI-Generated Content policy: https://support.google.com/googleplay/android-developer/answer/14094294
- Best practices to safeguard AI-generated content: https://support.google.com/googleplay/android-developer/answer/16353813
- AI label for store assets: https://support.google.com/googleplay/android-developer/answer/17262077

The questionnaire is only visible inside Play Console, so the question wording below is approximate;
match each answer to the closest question.

## 1. IARC questionnaire

**Email for IARC correspondence:** the developer email (still to be added; rating certificates and
any refusal notices go there, so use an inbox that is read).

**Category:** the non-game category for utilities / productivity / communication / other (wording in
the Console: "Utility, Productivity, Communication, or Other" or similar). Not "Game", even though
the manifest has `android:appCategory="game"`.

**How to answer.** The rating covers content users can meet in the app. The app ships no content of
its own, but the on-device model generates free text on any topic the user asks about, and the web
tools can pull in text from any public page. Google warns that misrepresenting content can lead to
removal, and reviewers of AI apps test by asking for exactly what the app should refuse. So answer
for what the models can realistically produce, not for the happy path. The target audience is 18+
anyway, so a higher rating costs nothing.

| Topic (approximate question) | Recommended answer | Reasoning |
|---|---|---|
| Violence, blood, gore (depictions) | No images or video. If the form has a text/reference option: references to violence possible | The app has no visuals of its own; models can describe violence in text when asked (e.g. history, news). |
| Fear / horror | No | No such built-in content. |
| Sexual content / nudity | No built-in content. If asked whether content may contain sexual references: Yes, mild references possible | The catalog models are standard, safety-tuned models that refuse explicit content, but can discuss sexual health or literature. |
| Strong language / profanity | Yes, may occur | A model can repeat or produce swear words on request, and fetched web pages can contain them. |
| Crude humor | Yes, may occur | Same reason. |
| Drugs, alcohol, tobacco (references) | Yes, references may occur | Models answer questions about them; the app does not promote them. |
| Gambling / simulated gambling | No | None. |
| Discrimination / hate | No (not intended; policy-prohibited) | Models are not designed to produce it; offensive output can be reported. |
| Users can interact or exchange content with other users | **No** | No user-to-user communication. Network sharing only lets the user's own devices on their local network use the engine. |
| Shares the user's physical location with other users | **No** | Location goes only to the on-device model (and possibly into a search query to the search provider, not to other users). |
| Digital purchases | **No** | Free, no in-app purchases. |
| Unrestricted internet access (browser / search engine) | **Yes** | The model can search the web and read any public web page and show that text. |
| Generative AI / AI-generated content (if the questionnaire asks) | **Yes**: on-device text generation (and image understanding) by open language models in response to the user's prompts | |

Expected result: a teen-or-mature rating in most territories (unrestricted internet plus possible
strong language). If a rating authority later overrides it, retake the questionnaire. Retake it
whenever features change (for example new tools, image generation, voice).

## 2. Target audience and content

- **Target age groups:** 18 and over only. (EU law sets the digital-consent age at 13 to 16
  depending on the country; 18+ keeps the app clearly outside the Families policy and children's
  rules, and matches the privacy policy.)
- **Could the store listing unintentionally appeal to children?** No (no cartoon characters, no
  child-oriented language). Keep the icon, feature graphic and screenshots neutral.
- Do not opt in to the Families / "Teacher approved" programs.

## 3. Generative AI requirements (Play AI-Generated Content policy)

What the policy requires, and how the app meets it:

| Requirement (from the policy) | DarkProof status / action |
|---|---|
| Apps that generate content with AI must comply with all Developer Policies, **prohibiting and preventing** Restricted Content (e.g. child sexual abuse material) and content that enables Deceptive Behavior. | Default model catalog lists only standard instruct models, no "uncensored"/"abliterated" models. **Gap to close:** the in-app Hugging Face search lets a user download *any* GGUF model, including uncensored ones. For the Play flavor, consider hiding or warning on repos whose names contain `abliterated`, `uncensored`, `nsfw`, etc., and ship a default system prompt that tells the model to refuse sexual content involving minors, instructions for serious harm, and deception such as fake official documents. |
| **In-app reporting/flagging** that lets users report offensive AI content to the developer **without leaving the app**. | Report button on every answer, with reason, optional note, Send; sends reason, note and the answer text to the developer's form. Make sure it works offline-gracefully (tell the user if sending failed) and is visible in screenshots/video for review. |
| Developers should use reports to inform content filtering and moderation. | Review reports regularly; record what changed (catalog, system prompt, filters). Delete reports within 90 days as the privacy policy promises. |
| Examples of violations: deepfake sexual material, scams, content encouraging self-harm or dangerous acts, deceptive election content, bullying, apps primarily intended to be sexually gratifying, fake official documents, **malicious code creation**. | The app is a general assistant, not marketed for any of these. Note for review: `create_tool` lets the model write JavaScript tools; mitigations are the mandatory approval dialog (code + hosts shown), the sandboxed interpreter with no Android API/file/contact access, and the host allowlist. Mention this in App access notes if asked. |
| Best practices: filters/classifiers on inputs and outputs, safety testing per Google SAIF and the OWASP GenAI Red Teaming Guide. | Recommended before production: a short red-team pass with the default models (ask for CSAM-adjacent, weapons, self-harm, scam content) and record the results; fix the system prompt where models comply. |

Other AI-related disclosures:

- **No separate "Generative AI" form could be confirmed** in Google's Help Center on 2026-12-03
  (some third-party blogs mention one). If the Console shows an AI declaration under App content,
  answer: the app generates text (and reads images) with open-weight models that run entirely on the
  device; prompts and outputs are not sent to the developer or any AI provider; users can report
  output in-app; web search queries written by the model go to the user's chosen search provider.
- **AI label on store assets:** when uploading the icon, feature graphic, screenshots or video, tick
  the "AI-generated content" checkbox for any asset that was made or edited with AI tools.
- **Store listing honesty:** the description says the models can be wrong or offensive and that the
  app is for adults; keep that.
- **Device and Network Abuse policy:** downloaded models are data, not executable code. Custom tools
  are JavaScript run in an interpreter without direct Android API access, which the policy allows for
  interpreted code, but such code "must not allow potential violations of Google Play policies";
  the approval dialog and sandbox are the answer to that.
