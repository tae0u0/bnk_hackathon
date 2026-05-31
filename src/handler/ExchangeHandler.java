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

public class ExchangeHandler {

    private static final Map<String, Double> RATES = Map.of(
            "USD", 1380.0, "JPY", 9.2, "EUR", 1490.0, "CNY", 190.0);
    private static final double FEE_RATE = 0.015;

    // GET /exchange/rates
    public static void handleRates(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Double> e : RATES.entrySet()) {
            if (!first) sb.append(","); first = false;
            sb.append("\"").append(e.getKey()).append("\":").append(e.getValue());
        }
        HttpUtil.sendJson(exchange, 200, sb.append("}").toString());
    }

    // GET /exchange/convert?from=USD&to=KRW&amount=100
    public static void handleConvert(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String from = HttpUtil.queryParam(exchange, "from");
        String to   = HttpUtil.queryParam(exchange, "to");
        long amount = HttpUtil.parseLong(HttpUtil.queryParam(exchange, "amount"));

        if (from == null || to == null || amount <= 0) {
            HttpUtil.sendText(exchange, 400, "from, to, amount required"); return;
        }
        double result;
        try { result = convert(from, to, amount); }
        catch (IllegalArgumentException e) { HttpUtil.sendText(exchange, 400, e.getMessage()); return; }

        long fee = Math.round(result * FEE_RATE);
        HttpUtil.sendJson(exchange, 200,
                "{\"from\":\"" + from + "\",\"to\":\"" + to + "\","
              + "\"inputAmount\":" + amount + ","
              + "\"convertedAmount\":" + Math.round(result) + ","
              + "\"fee\":" + fee + ","
              + "\"netAmount\":" + (Math.round(result) - fee) + "}");
    }

    // POST /exchange/execute  body: accountNumber=xxx&from=KRW&to=USD&amount=100000
    public static void handleExecute(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        String from   = p.get("from");
        String to     = p.get("to");
        long amount   = HttpUtil.parseLong(p.get("amount"));

        Account account = AccountStorage.get(p.get("accountNumber"));
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        double converted;
        try { converted = convert(from, to, amount); }
        catch (IllegalArgumentException e) { HttpUtil.sendText(exchange, 400, e.getMessage()); return; }

        long fee  = Math.round(converted * FEE_RATE);
        long net  = Math.round(converted) - fee;
        long cost = from.equals("KRW") ? amount : (long) Math.ceil(convert(to, "KRW", amount + fee));

        boolean insufficient = false;
        long newBalance = 0;
        synchronized (AccountStorage.getLock()) {
            if (account.getBalance() < cost) { insufficient = true; }
            else { newBalance = account.getBalance() - cost; account.setBalance(newBalance); }
        }
        if (insufficient) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }

        TransactionStorage.save(new Transaction("EXCHANGE", account.accountNumber, cost, newBalance, from + "→" + to));
        AlertStorage.notify(username, "EXCHANGE", amount + " " + from + " → " + net + " " + to + " 환전 완료");

        HttpUtil.sendJson(exchange, 200,
                "{\"from\":\"" + from + "\",\"to\":\"" + to + "\","
              + "\"inputAmount\":" + amount + ",\"netAmount\":" + net + ","
              + "\"fee\":" + fee + ",\"balanceAfter\":" + newBalance + "}");
    }

    private static double convert(String from, String to, long amount) {
        if (from.equals("KRW") && RATES.containsKey(to))   return amount / RATES.get(to);
        if (RATES.containsKey(from) && to.equals("KRW"))   return amount * RATES.get(from);
        if (RATES.containsKey(from) && RATES.containsKey(to)) return amount * RATES.get(from) / RATES.get(to);
        throw new IllegalArgumentException("unsupported currency: " + from + " or " + to);
    }
}
