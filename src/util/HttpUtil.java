package util;

import com.sun.net.httpserver.HttpExchange;
import storage.UserStorage;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpUtil {

    public static String auth(HttpExchange exchange) throws IOException {
        String token = exchange.getRequestHeaders().getFirst("Authorization");
        if (token == null) token = queryParam(exchange, "token");
        String username = UserStorage.getUsernameByToken(token);
        if (username == null) { sendText(exchange, 401, "unauthorized"); return null; }
        return username;
    }

    public static boolean isPost(HttpExchange exchange) throws IOException {
        if (handleOptions(exchange)) return false;
        if (exchange.getRequestMethod().equalsIgnoreCase("POST")) return true;
        sendText(exchange, 405, "Method Not Allowed");
        return false;
    }

    public static boolean isGet(HttpExchange exchange) throws IOException {
        if (handleOptions(exchange)) return false;
        if (exchange.getRequestMethod().equalsIgnoreCase("GET")) return true;
        sendText(exchange, 405, "Method Not Allowed");
        return false;
    }

    private static boolean handleOptions(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) return false;
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Authorization, Content-Type");
        exchange.getResponseHeaders().set("Access-Control-Max-Age", "86400");
        exchange.sendResponseHeaders(204, -1);
        exchange.getResponseBody().close();
        return true;
    }

    public static Map<String, String> parseBody(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        String raw = new String(bytes, StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                String k = URLDecoder.decode(kv[0].trim(), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(kv[1].trim(), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    public static String queryParam(HttpExchange exchange, String key) {
        String q = exchange.getRequestURI().getQuery();
        if (q == null) return null;
        for (String pair : q.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key))
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
        }
        return null;
    }

    public static long parseLong(String s) {
        try { return s != null ? Long.parseLong(s) : 0; }
        catch (NumberFormatException e) { return 0; }
    }

    public static String toJsonArray(String[] items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.length; i++) {
            sb.append(items[i]);
            if (i < items.length - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public static void sendJson(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    public static void sendText(HttpExchange exchange, int code, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }
}
