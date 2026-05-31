package handler;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

public class StaticHandler {

    private static final String STATIC_DIR = "static";

    private static final Map<String, String> MIME = Map.of(
            "html", "text/html; charset=UTF-8",
            "css",  "text/css",
            "js",   "application/javascript",
            "png",  "image/png",
            "jpg",  "image/jpeg",
            "jpeg", "image/jpeg",
            "gif",  "image/gif",
            "ico",  "image/x-icon"
    );

    public static void handle(HttpExchange exchange) throws IOException {
        String uri = exchange.getRequestURI().getPath();

        String filePath;
        if (uri.equals("/") || uri.equals("/index.html")) {
            filePath = STATIC_DIR + "/index.html";
        } else if (uri.startsWith("/static/")) {
            filePath = STATIC_DIR + uri.substring("/static".length());
        } else {
            filePath = STATIC_DIR + uri;
        }

        Path path = Paths.get(filePath);
        if (!Files.exists(path) || Files.isDirectory(path)) {
            Path index = Paths.get(STATIC_DIR, "index.html");
            if (Files.exists(index)) {
                serveFile(exchange, index, "text/html; charset=UTF-8");
            } else {
                exchange.sendResponseHeaders(404, 0);
                exchange.getResponseBody().close();
            }
            return;
        }

        String ext = getExtension(path.getFileName().toString());
        String mime = MIME.getOrDefault(ext, "application/octet-stream");
        serveFile(exchange, path, mime);
    }

    private static void serveFile(HttpExchange exchange, Path path, String mime) throws IOException {
        byte[] data = Files.readAllBytes(path);
        exchange.getResponseHeaders().set("Content-Type", mime);
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    private static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }
}
