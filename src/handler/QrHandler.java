package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.QrCode;
import model.Transaction;
import storage.AccountStorage;
import storage.AlertStorage;
import storage.QrStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.Map;

public class QrHandler {

    // POST /qr/generate  body: accountNumber=xxx&amount=5000&memo=커피값
    public static void handleGenerate(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String accountNumber = p.get("accountNumber");
        long amount = HttpUtil.parseLong(p.get("amount"));

        if (accountNumber == null || amount <= 0) {
            HttpUtil.sendText(exchange, 400, "accountNumber and amount required"); return;
        }
        Account account = AccountStorage.get(accountNumber);
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        QrCode qr = QrStorage.create(accountNumber, amount, p.getOrDefault("memo", ""), username);
        HttpUtil.sendJson(exchange, 201,
                "{\"code\":\"" + qr.code + "\",\"amount\":" + qr.amount
              + ",\"memo\":\"" + qr.memo + "\",\"expiredAt\":" + qr.expiredAt + "}");
    }

    // GET /qr?code=ABC123
    public static void handleGet(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String code = HttpUtil.queryParam(exchange, "code");
        if (code == null) { HttpUtil.sendText(exchange, 400, "code required"); return; }

        QrCode qr = QrStorage.get(code);
        if (qr == null)       { HttpUtil.sendText(exchange, 404, "QR code not found"); return; }
        if (qr.isExpired())   { HttpUtil.sendText(exchange, 410, "QR code expired"); return; }
        if (qr.used)          { HttpUtil.sendText(exchange, 410, "QR code already used"); return; }

        Account to = AccountStorage.get(qr.toAccount);
        String owner = to != null ? to.ownerUsername : "unknown";
        HttpUtil.sendJson(exchange, 200,
                "{\"receiverName\":\"" + owner + "\",\"amount\":" + qr.amount
              + ",\"memo\":\"" + qr.memo + "\",\"expiredAt\":" + qr.expiredAt + "}");
    }

    // POST /qr/pay  body: code=ABC123&fromAccount=yyy
    public static void handlePay(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String code       = p.get("code");
        String fromNumber = p.get("fromAccount");
        if (code == null || fromNumber == null) {
            HttpUtil.sendText(exchange, 400, "code and fromAccount required"); return;
        }

        QrCode qr = QrStorage.get(code);
        if (qr == null)             { HttpUtil.sendText(exchange, 404, "QR code not found"); return; }
        if (qr.isExpired())         { HttpUtil.sendText(exchange, 410, "QR code expired"); return; }
        if (qr.used)                { HttpUtil.sendText(exchange, 410, "QR code already used"); return; }

        Account from = AccountStorage.get(fromNumber);
        Account to   = AccountStorage.get(qr.toAccount);
        if (from == null) { HttpUtil.sendText(exchange, 404, "fromAccount not found"); return; }
        if (to == null)   { HttpUtil.sendText(exchange, 404, "toAccount not found");   return; }
        if (!from.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }
        if (fromNumber.equals(qr.toAccount))      { HttpUtil.sendText(exchange, 400, "cannot pay yourself"); return; }

        long fromBalance, toBalance;
        synchronized (AccountStorage.getLock()) {
            if (from.getBalance() < qr.amount) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }
            fromBalance = from.getBalance() - qr.amount;
            toBalance   = to.getBalance()   + qr.amount;
            from.setBalance(fromBalance);
            to.setBalance(toBalance);
            qr.used = true;
        }

        String memo = "QR 송금" + (qr.memo.isEmpty() ? "" : ": " + qr.memo);
        TransactionStorage.save(new Transaction("TRANSFER_OUT", fromNumber,   qr.amount, fromBalance, memo));
        TransactionStorage.save(new Transaction("TRANSFER_IN",  qr.toAccount, qr.amount, toBalance,   memo));
        AlertStorage.notify(from.ownerUsername, "WITHDRAW", qr.amount + "원 QR 송금. 잔액: " + fromBalance + "원");
        AlertStorage.notify(to.ownerUsername,   "DEPOSIT",  qr.amount + "원 QR 입금. 잔액: " + toBalance  + "원");

        HttpUtil.sendJson(exchange, 200, "{\"amount\":" + qr.amount + ",\"fromBalance\":" + fromBalance + "}");
    }
}
