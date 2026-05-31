package handler;

import com.sun.net.httpserver.HttpExchange;
import model.AlertMessage;
import storage.AlertStorage;
import util.HttpUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class AlertHandler {

    // GET /alert/stream  SSE 구독
    public static void handleStream(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.getResponseHeaders().set("Connection", "keep-alive");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, 0);

        OutputStream os = exchange.getResponseBody();
        AlertStorage.subscribe(username, os);

        for (AlertMessage a : AlertStorage.getAlerts(username)) {
            os.write(a.toSseBytes());
            os.flush();
        }

        try {
            while (true) {
                Thread.sleep(20_000);
                os.write(": heartbeat\n\n".getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        } catch (InterruptedException | IOException e) {
            // 클라이언트 연결 종료
        } finally {
            AlertStorage.unsubscribe(username, os);
        }
    }

    // GET /alert/list
    public static void handleList(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        List<AlertMessage> alerts = AlertStorage.getAlerts(username);
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(alerts.stream().map(AlertMessage::toJson).toArray(String[]::new)));
    }

    // POST /alert/read  body: id=1
    public static void handleRead(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        long id = HttpUtil.parseLong(p.get("id"));

        if (AlertStorage.markRead(username, id)) {
            HttpUtil.sendText(exchange, 200, "marked as read");
        } else {
            HttpUtil.sendText(exchange, 404, "alert not found");
        }
    }
}
