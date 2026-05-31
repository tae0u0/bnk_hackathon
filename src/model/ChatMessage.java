package model;

public class ChatMessage {
    public final String username;
    public final String room;
    public final String content;
    public final long timestamp;

    public ChatMessage(String username, String room, String content) {
        this.username = username;
        this.room = room;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }

    public String toSseData() {
        return "data: {\"username\":\"" + username + "\","
                + "\"room\":\"" + room + "\","
                + "\"message\":\"" + content.replace("\"", "\\\"") + "\","
                + "\"time\":" + timestamp + "}\n\n";
    }
}
