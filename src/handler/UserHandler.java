package handler;

import com.sun.net.httpserver.HttpExchange;
import storage.UserStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.Map;

public class UserHandler {

    public static void handleRegister(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        Map<String, String> p = HttpUtil.parseBody(exchange);
        String username = p.get("username");
        String password = p.get("password");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            HttpUtil.sendText(exchange, 400, "username and password are required"); return;
        }
        if (UserStorage.register(username, password, p.get("name"), p.get("email"))) {
            HttpUtil.sendText(exchange, 201, "registered: " + username);
        } else {
            HttpUtil.sendText(exchange, 409, "username already exists: " + username);
        }
    }

    public static void handleLogin(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        Map<String, String> p = HttpUtil.parseBody(exchange);
        String token = UserStorage.login(p.get("username"), p.get("password"));
        if (token != null) {
            HttpUtil.sendText(exchange, 200, token);
        } else {
            HttpUtil.sendText(exchange, 401, "invalid username or password");
        }
    }

    public static void handleMe(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;
        String name  = UserStorage.getName(username);
        String email = UserStorage.getEmail(username);
        HttpUtil.sendJson(exchange, 200,
                "{\"username\":\"" + username + "\","
              + "\"name\":\"" + name + "\","
              + "\"email\":\"" + email + "\"}");
    }

    public static void handleLogout(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String token = exchange.getRequestHeaders().getFirst("Authorization");
        if (token != null) UserStorage.logout(token);
        HttpUtil.sendText(exchange, 200, "logged out");
    }

    public static void handleChangePassword(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;
        Map<String, String> p = HttpUtil.parseBody(exchange);
        String oldPw = p.get("oldPassword");
        String newPw = p.get("newPassword");
        if (oldPw == null || newPw == null || newPw.isBlank()) {
            HttpUtil.sendText(exchange, 400, "oldPassword and newPassword required"); return;
        }
        if (UserStorage.changePassword(username, oldPw, newPw)) {
            HttpUtil.sendText(exchange, 200, "password changed");
        } else {
            HttpUtil.sendText(exchange, 400, "incorrect old password");
        }
    }
}
