package storage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UserStorage {
    private static final Map<String, String> users    = new ConcurrentHashMap<>();
    private static final Map<String, String> sessions = new ConcurrentHashMap<>();
    private static final Map<String, String> names    = new ConcurrentHashMap<>();
    private static final Map<String, String> emails   = new ConcurrentHashMap<>();
    private static final Map<String, String> profilePaths = new ConcurrentHashMap<>();
    private static final Map<String, String> profileMimes = new ConcurrentHashMap<>();

    public static boolean register(String username, String password, String name, String email) {
        if (users.putIfAbsent(username, password) != null) return false;
        if (name  != null && !name.isBlank())  names.put(username, name);
        if (email != null && !email.isBlank()) emails.put(username, email);
        return true;
    }

    public static String getName(String username)  { return names.getOrDefault(username, ""); }
    public static String getEmail(String username) { return emails.getOrDefault(username, ""); }

    public static String login(String username, String password) {
        String stored = users.get(username);
        if (stored == null || !stored.equals(password)) return null;
        String token = UUID.randomUUID().toString();
        sessions.put(token, username);
        return token;
    }

    public static String getUsernameByToken(String token) {
        if (token == null) return null;
        return sessions.get(token);
    }

    public static void logout(String token) {
        sessions.remove(token);
    }

    public static boolean changePassword(String username, String oldPw, String newPw) {
        return users.replace(username, oldPw, newPw);
    }

    public static void setProfileImage(String username, String path, String mimeType) {
        profilePaths.put(username, path);
        profileMimes.put(username, mimeType);
    }

    public static String getProfileImagePath(String username) { return profilePaths.get(username); }
    public static String getProfileImageMime(String username) {
        return profileMimes.getOrDefault(username, "image/jpeg");
    }
}
