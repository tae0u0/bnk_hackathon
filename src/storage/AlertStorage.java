package storage;

import model.AlertMessage;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class AlertStorage {
    private static final Map<String, List<AlertMessage>> alerts  = new ConcurrentHashMap<>();
    private static final Map<String, List<OutputStream>> clients = new ConcurrentHashMap<>();

    public static void notify(String username, String type, String message) {
        AlertMessage alert = new AlertMessage(username, type, message);
        alerts.computeIfAbsent(username, k -> new CopyOnWriteArrayList<>()).add(alert);
        push(username, alert);
    }

    public static List<AlertMessage> getAlerts(String username) {
        return alerts.getOrDefault(username, List.of());
    }

    public static boolean markRead(String username, long id) {
        for (AlertMessage a : alerts.getOrDefault(username, List.of())) {
            if (a.id == id) { a.read = true; return true; }
        }
        return false;
    }

    public static void subscribe(String username, OutputStream os) {
        clients.computeIfAbsent(username, k -> new CopyOnWriteArrayList<>()).add(os);
    }

    public static void unsubscribe(String username, OutputStream os) {
        List<OutputStream> list = clients.get(username);
        if (list != null) list.remove(os);
    }

    private static void push(String username, AlertMessage alert) {
        List<OutputStream> list = clients.get(username);
        if (list == null || list.isEmpty()) return;
        byte[] data = alert.toSseBytes();
        List<OutputStream> dead = new ArrayList<>();
        for (OutputStream os : list) {
            try { os.write(data); os.flush(); }
            catch (IOException e) { dead.add(os); }
        }
        if (!dead.isEmpty()) list.removeAll(dead);
    }
}
