#include "mcp_http.h"

#include <cpp-httplib/httplib.h>

#include <condition_variable>
#include <deque>
#include <mutex>
#include <thread>
#include <utility>

namespace bmoe::server {

namespace {

// "http://host[:port]/path" as the origin httplib connects to and the path it posts to.
bool split_url(const std::string & url, std::string & origin, std::string & path) {
    const std::string scheme = "http://";
    if (url.compare(0, scheme.size(), scheme) != 0) return false;
    const size_t slash = url.find('/', scheme.size());
    origin = slash == std::string::npos ? url : url.substr(0, slash);
    path = slash == std::string::npos ? "/" : url.substr(slash);
    return origin.size() > scheme.size();
}

std::string one_line(const json & j) {
    return j.dump(-1, ' ', false, json::error_handler_t::replace);
}

class HttpTransport final : public JsonRpcTransport {
public:
    HttpTransport(const McpServerConfig & c, const std::string & origin, std::string path)
        : client_(origin), path_(std::move(path)), headers_(c.headers) {
        const int call_s = (c.timeout_ms > 0 ? c.timeout_ms : k_mcp_call_timeout_ms) / 1000;
        client_.set_connection_timeout(5, 0);
        // The call's own limit is JsonRpcConnection's (McpHub::call), which stops this transport;
        // the socket's is a little longer, so it never ends a call first.
        client_.set_read_timeout(call_s + 5, 0);
        client_.set_write_timeout(30, 0);
        client_.set_keep_alive(false);
        sender_ = std::thread([this] { send_loop(); });
    }

    ~HttpTransport() override {
        stop();
        if (sender_.joinable()) sender_.join();
    }

    bool write_line(const std::string & line) override {
        std::lock_guard<std::mutex> lk(m_);
        if (stopped_) return false;
        out_.push_back(line);
        cv_.notify_all();
        return true;
    }

    bool read_line(std::string & line) override {
        std::unique_lock<std::mutex> lk(m_);
        cv_.wait(lk, [&] { return stopped_ || !in_.empty(); });
        if (in_.empty()) return false;
        line = std::move(in_.front());
        in_.pop_front();
        return true;
    }

    void stop() override {
        {
            std::lock_guard<std::mutex> lk(m_);
            if (stopped_) return;
            stopped_ = true;
        }
        cv_.notify_all();
        client_.stop(); // a request in flight ends now
    }

private:
    void send_loop() {
        for (;;) {
            std::string line;
            {
                std::unique_lock<std::mutex> lk(m_);
                cv_.wait(lk, [&] { return stopped_ || !out_.empty(); });
                if (stopped_) return;
                line = std::move(out_.front());
                out_.pop_front();
            }
            post(line);
        }
    }

    void deliver(std::string line) {
        std::lock_guard<std::mutex> lk(m_);
        in_.push_back(std::move(line));
        cv_.notify_all();
    }

    // A request the server did not answer (unreachable, refused) gets the JSON-RPC error its caller
    // waits for, now rather than at its time limit. A notification or an answer waits for nothing.
    void fail(const json & msg, const std::string & why) {
        if (!msg.is_object() || !msg.contains("method") || !msg.contains("id") || msg["id"].is_null()) return;
        deliver(one_line(json{{"jsonrpc", "2.0"}, {"id", msg["id"]}, {"error", {{"code", -32000}, {"message", why}}}}));
    }

    // One message, or a batch of them.
    bool body_messages(const std::string & body) {
        const json j = json::parse(body, nullptr, false);
        if (j.is_array()) {
            for (const json & m : j)
                if (m.is_object()) deliver(one_line(m));
            return true;
        }
        if (j.is_object()) {
            deliver(one_line(j));
            return true;
        }
        return false;
    }

    // A text/event-stream: each event's `data:` lines, joined, are one message.
    void event_messages(const std::string & body) {
        std::string data;
        const auto flush = [&] {
            if (!data.empty()) body_messages(data);
            data.clear();
        };
        size_t pos = 0;
        while (pos < body.size()) {
            size_t nl = body.find('\n', pos);
            if (nl == std::string::npos) nl = body.size();
            std::string l = body.substr(pos, nl - pos);
            if (!l.empty() && l.back() == '\r') l.pop_back();
            if (l.empty()) {
                flush();
            } else if (l.rfind("data:", 0) == 0) {
                std::string d = l.substr(5);
                if (!d.empty() && d[0] == ' ') d.erase(0, 1);
                if (!data.empty()) data += '\n';
                data += d;
            }
            pos = nl + 1;
        }
        flush();
    }

    void post(const std::string & line) {
        const json msg = json::parse(line, nullptr, false);
        httplib::Headers h;
        for (const auto & [k, v] : headers_)
            h.emplace(k, v);
        h.emplace("Accept", "application/json, text/event-stream");
        if (!session_.empty()) h.emplace("Mcp-Session-Id", session_);
        auto res = client_.Post(path_, h, line, "application/json");
        if (!res) {
            fail(msg, "could not reach the MCP server: " + httplib::to_string(res.error()));
            return;
        }
        if (res->has_header("Mcp-Session-Id")) session_ = res->get_header_value("Mcp-Session-Id");
        if (res->status == 202 || res->status == 204) return; // a notification, taken
        const std::string type = res->get_header_value("Content-Type");
        if (res->status >= 400) {
            // A JSON-RPC error that names the request is the answer; anything else is said for it.
            const json j = json::parse(res->body, nullptr, false);
            if (j.is_object() && j.contains("error") && j.contains("id") && !j["id"].is_null()) {
                deliver(one_line(j));
                return;
            }
            fail(msg, "the MCP server answered HTTP " + std::to_string(res->status) +
                          (res->body.empty() ? std::string() : ": " + res->body.substr(0, 300)));
            return;
        }
        if (type.find("text/event-stream") != std::string::npos)
            event_messages(res->body);
        else if (!res->body.empty() && !body_messages(res->body))
            fail(msg, "the MCP server's answer is not JSON");
    }

    httplib::Client client_;
    const std::string path_;
    const std::map<std::string, std::string> headers_;
    std::string session_; // the sender thread's only

    std::mutex m_;
    std::condition_variable cv_;
    std::deque<std::string> out_, in_;
    bool stopped_ = false;
    std::thread sender_;
};

} // namespace

std::unique_ptr<JsonRpcTransport> mcp_http_transport(const McpServerConfig & config, std::string & err) {
    std::string origin, path;
    if (!split_url(config.url, origin, path)) {
        err = "not a plain http URL: " + config.url;
        return nullptr;
    }
    return std::make_unique<HttpTransport>(config, origin, path);
}

} // namespace bmoe::server
