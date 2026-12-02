# DarkProof Intelligence

DarkProof Intelligence is a fork of [BigMoeOnEdge](https://github.com/Helldez/BigMoeOnEdge) by
Helldez, licensed under the Apache License 2.0 (see `LICENSE` and `THIRD_PARTY_LICENSES`).
"BigMoeOnEdge" and its logo belong to their owners; this fork does not use them as its brand.

Goal: the BigMoeOnEdge phone app, plus an agent with tools — web search, page reading, device
information, and tools the agent can create or download, run in a sandbox, with per-tool
permissions and approval.

## How the phone's tools work

The engine (`bmoe-server`) may not start programs on Android, and upstream's phone app runs it
`--chat-only` (no tools). This fork:

1. **Engine:** speaks MCP over HTTP (`server/mcp_http.cpp`, plain http on loopback) besides stdio,
   and reads such servers even in `--chat-only` and on Android. A server marked
   `"trust": "read"` in `mcp.json` has read-only tools: they are offered in plain chat (no
   workspace) and run without an approval card. `"prefix": false` keeps the tools' own names.
   In plain chat with such tools, a short system prompt gives the date and when to use them.
2. **App:** runs a small MCP server inside its own process (`tools/ToolServer.kt`, loopback, random
   port, bearer key, `mcp.json` written 0600 before the engine starts) with three tools:
   - `web_search`: DuckDuckGo's HTML results (no key), Wikipedia search as the fallback.
   - `web_fetch`: a page as plain text (main content, no scripts/menus), redirects followed by hand
     so no hop reaches the phone or its local network.
   - `device_info`: model, chip, Android, memory, storage, battery, thermal, network, time.
3. **Chat UI:** tool calls show as cards (🔎 / 📄 / 📱) that open to what the tool returned.

## Changes from upstream

Apache-2.0 section 4(b): files changed in this fork are listed here and carry a `DarkProof` comment
where the change is made.

| File | Change |
|---|---|
| `examples/android/app/build.gradle` | `applicationId` `com.darkproof.intelligence` (installs beside upstream's app); `ndkVersion` so native libraries are stripped |
| `examples/android/app/src/main/res/values/strings.xml` | App name "DarkProof Intelligence" |
| `server/mcp.h`, `server/mcp.cpp` | MCP servers by `url` (plain http), `headers`, `trust`, `prefix` |
| `server/mcp_http.h`, `server/mcp_http.cpp` | New: the HTTP transport for MCP |
| `server/CMakeLists.txt` | `mcp_http.cpp` in `bmoe_server_core`, linked with cpp-httplib |
| `server/agent.cpp` | Trusted MCP tools in plain chat, no approval for them; short prompt; card titles |
| `server/http_server.cpp` | Read http MCP servers in `--chat-only` and where programs may not start |
| `examples/android/app/src/main/java/io/bigmoeonedge/app/tools/*` | New: the app's tool server and tools |
| `examples/android/app/src/main/java/io/bigmoeonedge/app/engine/EngineService.kt` | Start the tool server before the engine; notification title |
| `examples/android/app/src/main/java/io/bigmoeonedge/app/chat/ChatModels.kt`, `Transcript.kt` | Tool items' fields; argument deltas ignored |
| `examples/android/app/src/main/java/io/bigmoeonedge/app/ui/ChatItems.kt` | Tool cards; empty tool-call rounds not drawn |
| `examples/android/app/src/main/java/io/bigmoeonedge/app/ui/Theme.kt` | Wordmark "DarkProof" |
| `examples/android/app/src/test/java/io/bigmoeonedge/app/tools/WebToolsTest.kt` | New: parser and protocol tests |

## Branches

- `main`: mirror of upstream `main`.
- `darkproof/main`: this fork's work. Rebase onto upstream regularly; keep changes in separate
  modules where possible so rebases stay cheap.

## Roadmap

1. Rebrand and own signing key; build and install on a test phone. *(done, debug build)*
2. Web search, page reading and device info in plain chat. *(done: see above)*
3. Settings: tools on/off, search provider choice (DuckDuckGo, Brave/Tavily key, own SearXNG).
4. More phone tools behind runtime permissions: location, calendar, clipboard, camera/photos.
5. Self-made and downloaded tools: sandboxed JavaScript or declarative HTTP-API tools with a
   permission manifest, one-time approval, versioning and a signed catalog.
6. Google Play release: target SDK bump, release signing, privacy policy, data-safety form,
   in-app reporting of AI output, a catalog without uncensored models, closed test (12 testers,
   14 days).
