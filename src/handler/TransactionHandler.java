package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.Transaction;
import storage.AccountStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.List;

public class TransactionHandler {

    // GET /transactions?accountNumber=xxx[&type=][&from=yyyyMMdd][&to=yyyyMMdd][&limit=][&offset=]
    public static void handle(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String accountNumber = HttpUtil.queryParam(exchange, "accountNumber");
        if (accountNumber == null) { HttpUtil.sendText(exchange, 400, "accountNumber required"); return; }

        Account account = AccountStorage.get(accountNumber);
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        String type    = HttpUtil.queryParam(exchange, "type");
        Long   from    = parseDate(HttpUtil.queryParam(exchange, "from"), false);
        Long   to      = parseDate(HttpUtil.queryParam(exchange, "to"),   true);
        int    limit   = (int) HttpUtil.parseLong(HttpUtil.queryParam(exchange, "limit"));
        int    offset  = (int) HttpUtil.parseLong(HttpUtil.queryParam(exchange, "offset"));

        List<Transaction> txs = TransactionStorage.getFiltered(accountNumber, type, from, to, offset, limit);
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(txs.stream().map(Transaction::toJson).toArray(String[]::new)));
    }

    private static Long parseDate(String yyyyMMdd, boolean endOfDay) {
        if (yyyyMMdd == null || yyyyMMdd.length() != 8) return null;
        try {
            long ts = new SimpleDateFormat("yyyyMMdd").parse(yyyyMMdd).getTime();
            return endOfDay ? ts + 86_400_000L - 1 : ts;
        } catch (Exception e) { return null; }
    }
}
