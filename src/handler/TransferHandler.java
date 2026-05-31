package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.Transaction;
import storage.AccountStorage;
import storage.AlertStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.Map;

public class TransferHandler {

    // POST /transfer  body: fromAccount=xxx&toAccount=yyy&amount=30000&memo=용돈
    public static void handle(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String fromNumber = p.get("fromAccount");
        String toNumber   = p.get("toAccount");
        long amount       = HttpUtil.parseLong(p.get("amount"));
        String memo       = p.getOrDefault("memo", "이체");

        if (fromNumber == null || toNumber == null) {
            HttpUtil.sendText(exchange, 400, "fromAccount and toAccount required"); return;
        }
        if (amount <= 0)                   { HttpUtil.sendText(exchange, 400, "amount must be positive"); return; }
        if (fromNumber.equals(toNumber))   { HttpUtil.sendText(exchange, 400, "same account"); return; }

        Account from = AccountStorage.get(fromNumber);
        Account to   = AccountStorage.get(toNumber);
        if (from == null) { HttpUtil.sendText(exchange, 404, "fromAccount not found"); return; }
        if (to == null)   { HttpUtil.sendText(exchange, 404, "toAccount not found");   return; }
        if (!from.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        long fromBalance, toBalance;
        synchronized (AccountStorage.getLock()) {
            if (from.getBalance() < amount) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }
            fromBalance = from.getBalance() - amount;
            toBalance   = to.getBalance()   + amount;
            from.setBalance(fromBalance);
            to.setBalance(toBalance);
        }

        TransactionStorage.save(new Transaction("TRANSFER_OUT", fromNumber, amount, fromBalance, memo));
        TransactionStorage.save(new Transaction("TRANSFER_IN",  toNumber,   amount, toBalance,   memo));
        AlertStorage.notify(from.ownerUsername, "WITHDRAW", amount + "원이 이체되었습니다. 잔액: " + fromBalance + "원");
        AlertStorage.notify(to.ownerUsername,   "DEPOSIT",  amount + "원이 입금되었습니다. 잔액: " + toBalance  + "원");

        HttpUtil.sendJson(exchange, 200, "{\"fromBalance\":" + fromBalance + ",\"amount\":" + amount + "}");
    }
}
