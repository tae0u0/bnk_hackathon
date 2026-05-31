package handler;

import com.sun.net.httpserver.HttpExchange;
import storage.UserStorage;
import util.HttpUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class ProfileHandler {

    private static final String UPLOAD_DIR = "uploads";

    // POST /upload  multipart/form-data
    public static void handleUpload(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.contains("multipart/form-data")) {
            HttpUtil.sendText(exchange, 400, "Content-Type must be multipart/form-data"); return;
        }
        String boundary = extractBoundary(contentType);
        if (boundary == null) { HttpUtil.sendText(exchange, 400, "boundary not found"); return; }

        byte[] body = exchange.getRequestBody().readAllBytes();
        MultipartFile file = extractFile(body, boundary);
        if (file == null) { HttpUtil.sendText(exchange, 400, "file not found in request"); return; }

        String ext = getExtension(file.filename);
        if (!isAllowedExtension(ext)) {
            HttpUtil.sendText(exchange, 400, "only jpg, jpeg, png, gif allowed"); return;
        }

        Files.createDirectories(Paths.get(UPLOAD_DIR));
        Path savePath = Paths.get(UPLOAD_DIR, username + "_profile." + ext);
        Files.write(savePath, file.data);

        UserStorage.setProfileImage(username, savePath.toString(), file.mimeType);
        HttpUtil.sendText(exchange, 200, "profile image uploaded: " + savePath.getFileName());
    }

    // GET /profile?username=hong
    public static void handleGetProfile(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.queryParam(exchange, "username");
        if (username == null) { HttpUtil.sendText(exchange, 400, "username required"); return; }

        String imagePath = UserStorage.getProfileImagePath(username);
        if (imagePath == null) { HttpUtil.sendText(exchange, 404, "no profile image for: " + username); return; }

        Path path = Paths.get(imagePath);
        if (!Files.exists(path)) { HttpUtil.sendText(exchange, 404, "image file not found"); return; }

        byte[] imageData = Files.readAllBytes(path);
        exchange.getResponseHeaders().set("Content-Type", UserStorage.getProfileImageMime(username));
        exchange.sendResponseHeaders(200, imageData.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(imageData); }
    }

    // --- multipart 파싱 ---

    private static class MultipartFile {
        String filename, mimeType;
        byte[] data;
        MultipartFile(String filename, String mimeType, byte[] data) {
            this.filename = filename; this.mimeType = mimeType; this.data = data;
        }
    }

    private static MultipartFile extractFile(byte[] body, String boundary) {
        byte[] delimiter  = ("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] headerEnd  = "\r\n\r\n".getBytes(StandardCharsets.UTF_8);
        byte[] nextBound  = ("\r\n--" + boundary).getBytes(StandardCharsets.UTF_8);

        int partStart = indexOf(body, delimiter, 0);
        if (partStart < 0) return null;

        int headersStart = partStart + delimiter.length;
        int headersEnd   = indexOf(body, headerEnd, headersStart);
        if (headersEnd < 0) return null;

        String headers = new String(body, headersStart, headersEnd - headersStart, StandardCharsets.UTF_8);
        Map<String, String> headerMap = parseHeaders(headers);

        String disposition = headerMap.getOrDefault("content-disposition", "");
        if (!disposition.contains("filename=")) return null;

        String filename = extractParam(disposition, "filename");
        String mimeType = headerMap.getOrDefault("content-type", "application/octet-stream").trim();

        int dataStart = headersEnd + headerEnd.length;
        int dataEnd   = indexOf(body, nextBound, dataStart);
        if (dataEnd < 0) return null;

        byte[] data = new byte[dataEnd - dataStart];
        System.arraycopy(body, dataStart, data, 0, data.length);
        return new MultipartFile(filename, mimeType, data);
    }

    private static Map<String, String> parseHeaders(String raw) {
        Map<String, String> map = new HashMap<>();
        for (String line : raw.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) map.put(line.substring(0, colon).toLowerCase().trim(), line.substring(colon + 1).trim());
        }
        return map;
    }

    private static String extractParam(String header, String param) {
        for (String part : header.split(";")) {
            part = part.trim();
            if (part.toLowerCase().startsWith(param + "="))
                return part.substring(param.length() + 1).replace("\"", "").trim();
        }
        return "unknown";
    }

    private static String extractBoundary(String contentType) {
        for (String part : contentType.split(";")) {
            part = part.trim();
            if (part.startsWith("boundary=")) return part.substring("boundary=".length());
        }
        return null;
    }

    private static int indexOf(byte[] source, byte[] target, int from) {
        outer:
        for (int i = from; i <= source.length - target.length; i++) {
            for (int j = 0; j < target.length; j++) {
                if (source[i + j] != target[j]) continue outer;
            }
            return i;
        }
        return -1;
    }

    private static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    private static boolean isAllowedExtension(String ext) {
        return ext.equals("jpg") || ext.equals("jpeg") || ext.equals("png") || ext.equals("gif");
    }
}
