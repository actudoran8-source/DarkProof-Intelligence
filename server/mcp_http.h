// DarkProof: MCP servers over HTTP, the protocol's "streamable HTTP" transport, plain http only.
// Every message the client writes is POSTed to the server's URL from a thread of its own, so a
// stop is seen while a call runs; the answer (a JSON body, or a text/event-stream of them) is read
// back as lines, which JsonRpcConnection takes as it takes a program's stdout. For a tool server on
// this machine: the phone app's own tools (web search, a page read, the device), which an Android
// server may not start as a program (docs/agent.md, "MCP servers").
#pragma once

#include "json_rpc.h"
#include "mcp.h"

#include <memory>
#include <string>

namespace bmoe::server {

// The transport to `config.url`; null with the reason when it is not a plain http URL.
std::unique_ptr<JsonRpcTransport> mcp_http_transport(const McpServerConfig & config, std::string & err);

} // namespace bmoe::server
