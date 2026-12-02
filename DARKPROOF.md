# DarkProof Intelligence

DarkProof Intelligence is a fork of [BigMoeOnEdge](https://github.com/Helldez/BigMoeOnEdge) by
Helldez, licensed under the Apache License 2.0 (see `LICENSE` and `THIRD_PARTY_LICENSES`).
"BigMoeOnEdge" and its logo belong to their owners; this fork does not use them as its brand.

Goal: the BigMoeOnEdge phone app, plus an agent with tools — web search, page reading, device
information, and tools the agent can create or download, run in a sandbox, with per-tool
permissions and approval.

## Changes from upstream

Apache-2.0 section 4(b): files changed in this fork are listed here and carry a `DarkProof` comment
where the change is made.

| File | Change |
|---|---|
| `examples/android/app/build.gradle` | `applicationId` `com.darkproof.intelligence` (installs beside upstream's app); `ndkVersion` so native libraries are stripped |
| `examples/android/app/src/main/res/values/strings.xml` | App name "DarkProof Intelligence" |

## Branches

- `main`: mirror of upstream `main`.
- `darkproof/main`: this fork's work. Rebase onto upstream regularly; keep changes in separate
  modules where possible so rebases stay cheap.

## Roadmap

1. Rebrand and own signing key; build and install on a test phone. *(in progress)*
2. Agent mode on Android: drop `--chat-only` behind a setting, workspace in app storage, tool cards
   and approval UI in the Kotlin app.
3. HTTP (streamable) MCP client in `bmoe-server` (today it starts stdio servers only, which Android
   forbids) and an in-app MCP server exposing Android tools: `web_search`, `fetch_url`,
   `device_info`, battery/thermal, network; opt-in clipboard, calendar, location, camera.
4. Self-made and downloaded tools: sandboxed JavaScript or declarative HTTP-API tools with a
   permission manifest, one-time approval, versioning and a signed catalog.
5. Google Play release: target SDK bump, release signing, privacy policy, data-safety form,
   in-app reporting of AI output, a catalog without uncensored models, closed test (12 testers,
   14 days).
