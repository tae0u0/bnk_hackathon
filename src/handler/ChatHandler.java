package handler;

import com.sun.net.httpserver.HttpExchange;
import model.ChatMessage;
import storage.ChatStorage;
import util.HttpUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ChatHandler {

    // POST /chat/send  body: room=general&message=안녕하세요
    public static void handleSend(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String room    = p.getOrDefault("room", "general");
        String content = p.get("message");
        if (content == null || content.isBlank()) {
            HttpUtil.sendText(exchange, 400, "message is required"); return;
        }
        ChatStorage.addMessage(new ChatMessage(username, room, content));
        HttpUtil.sendText(exchange, 200, "sent");
    }

    // GET /chat/messages?room=general
    public static void handleMessages(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String room = HttpUtil.queryParam(exchange, "room");
        if (room == null) room = "general";

        List<ChatMessage> msgs = ChatStorage.getMessages(room);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < msgs.size(); i++) {
            ChatMessage m = msgs.get(i);
            sb.append("{\"username\":\"").append(m.username).append("\",")
              .append("\"message\":\"").append(m.content.replace("\"", "\\\"")).append("\",")
              .append("\"time\":").append(m.timestamp).append("}");
            if (i < msgs.size() - 1) sb.append(",");
        }
        HttpUtil.sendJson(exchange, 200, sb.append("]").toString());
    }

    // GET /chat/stream?room=general  SSE
    public static void handleStream(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String room = HttpUtil.queryParam(exchange, "room");
        if (room == null) room = "general";

        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.getResponseHeaders().set("Connection", "keep-alive");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, 0);

        OutputStream os = exchange.getResponseBody();
        ChatStorage.subscribe(room, os);

        for (ChatMessage msg : ChatStorage.getMessages(room)) {
            os.write(msg.toSseData().getBytes(StandardCharsets.UTF_8));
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
            ChatStorage.unsubscribe(room, os);
        }
    }
}
