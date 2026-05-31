package model;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

public class AlertMessage {
    private static final AtomicLong counter = new AtomicLong(1);

    public final long id;
    public final String username;
    public final String type;
    public final String message;
    public boolean read;
    public final long createdAt;

    public AlertMessage(String username, String type, String message) {
        this.id = counter.getAndIncrement();
        this.username = username;
        this.type = type;
        this.message = message;
        this.read = false;
        this.createdAt = System.currentTimeMillis();
    }

    public String toJson() {
        return "{\"id\":" + id + ","
             + "\"type\":\"" + type + "\","
             + "\"message\":\"" + message.replace("\"", "\\\"") + "\","
             + "\"read\":" + read + ","
             + "\"createdAt\":" + createdAt + "}";
    }

    public byte[] toSseBytes() {
        return ("data: " + toJson() + "\n\n").getBytes(StandardCharsets.UTF_8);
    }
}
