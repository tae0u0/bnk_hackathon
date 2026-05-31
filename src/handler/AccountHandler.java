package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.Transaction;
import storage.AccountStorage;
import storage.AlertStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class AccountHandler {

    // POST /account/create  body: type=입출금|적금|예금
    public static void handleCreate(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String type = p.get("type");
        if (type == null || (!type.equals("입출금") && !type.equals("적금") && !type.equals("예금"))) {
            HttpUtil.sendText(exchange, 400, "type must be 입출금, 적금, or 예금"); return;
        }
        HttpUtil.sendJson(exchange, 201, AccountStorage.create(username, type).toJson());
    }

    // GET /account/list
    public static void handleList(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        List<Account> list = AccountStorage.getByUsername(username);
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(list.stream().map(Account::toJson).toArray(String[]::new)));
    }

    // GET /account?number=xxx
    public static void handleGet(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String number = HttpUtil.queryParam(exchange, "number");
        if (number == null) { HttpUtil.sendText(exchange, 400, "number required"); return; }

        Account account = AccountStorage.get(number);
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        HttpUtil.sendJson(exchange, 200, account.toJson());
    }

    // POST /account/deposit  body: accountNumber=xxx&amount=10000
    public static void handleDeposit(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        Account account = resolveOwned(exchange, p.get("accountNumber"), username);
        if (account == null) return;

        long amount = HttpUtil.parseLong(p.get("amount"));
        if (amount <= 0) { HttpUtil.sendText(exchange, 400, "amount must be positive"); return; }

        long newBalance;
        synchronized (AccountStorage.getLock()) {
            newBalance = account.getBalance() + amount;
            account.setBalance(newBalance);
        }
        TransactionStorage.save(new Transaction("DEPOSIT", account.accountNumber, amount, newBalance, "입금"));
        AlertStorage.notify(username, "DEPOSIT", amount + "원이 입금되었습니다. 잔액: " + newBalance + "원");
        HttpUtil.sendJson(exchange, 200, "{\"balance\":" + newBalance + ",\"amount\":" + amount + "}");
    }

    // POST /account/withdraw  body: accountNumber=xxx&amount=5000
    public static void handleWithdraw(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        Account account = resolveOwned(exchange, p.get("accountNumber"), username);
        if (account == null) return;

        long amount = HttpUtil.parseLong(p.get("amount"));
        if (amount <= 0) { HttpUtil.sendText(exchange, 400, "amount must be positive"); return; }

        boolean insufficient = false;
        long newBalance = 0;
        synchronized (AccountStorage.getLock()) {
            if (account.getBalance() < amount) { insufficient = true; }
            else { newBalance = account.getBalance() - amount; account.setBalance(newBalance); }
        }
        if (insufficient) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }

        TransactionStorage.save(new Transaction("WITHDRAW", account.accountNumber, amount, newBalance, "출금"));
        AlertStorage.notify(username, "WITHDRAW", amount + "원이 출금되었습니다. 잔액: " + newBalance + "원");
        HttpUtil.sendJson(exchange, 200, "{\"balance\":" + newBalance + ",\"amount\":" + amount + "}");
    }

    public static Account resolveOwned(HttpExchange exchange, String number, String username) throws IOException {
        if (number == null) { HttpUtil.sendText(exchange, 400, "accountNumber required"); return null; }
        Account a = AccountStorage.get(number);
        if (a == null) { HttpUtil.sendText(exchange, 404, "account not found"); return null; }
        if (!a.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return null; }
        return a;
    }
}
