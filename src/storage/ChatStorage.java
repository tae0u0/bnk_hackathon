package storage;

import model.ChatMessage;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class ChatStorage {
    private static final List<ChatMessage> messages    = new CopyOnWriteArrayList<>();
    private static final Map<String, List<OutputStream>> roomClients = new ConcurrentHashMap<>();

    public static void addMessage(ChatMessage msg) {
        messages.add(msg);
        broadcast(msg);
    }

    public static List<ChatMessage> getMessages(String room) {
        return messages.stream()
                .filter(m -> m.room.equals(room))
                .collect(Collectors.toList());
    }

    public static void subscribe(String room, OutputStream os) {
        roomClients.computeIfAbsent(room, k -> new CopyOnWriteArrayList<>()).add(os);
    }

    public static void unsubscribe(String room, OutputStream os) {
        List<OutputStream> list = roomClients.get(room);
        if (list != null) list.remove(os);
    }

    private static void broadcast(ChatMessage msg) {
        List<OutputStream> clients = roomClients.get(msg.room);
        if (clients == null || clients.isEmpty()) return;
        byte[] data = msg.toSseData().getBytes(StandardCharsets.UTF_8);
        List<OutputStream> dead = new ArrayList<>();
        for (OutputStream os : clients) {
            try { os.write(data); os.flush(); }
            catch (IOException e) { dead.add(os); }
        }
        if (!dead.isEmpty()) clients.removeAll(dead);
    }
}
