package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.Savings;
import model.SavingsProduct;
import model.Transaction;
import storage.AccountStorage;
import storage.AlertStorage;
import storage.SavingsStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class SavingsHandler {

    // GET /savings/products
    public static void handleProducts(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        List<SavingsProduct> products = SavingsStorage.getProducts();
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(products.stream().map(SavingsProduct::toJson).toArray(String[]::new)));
    }

    // POST /savings/join  body: productId=1&accountNumber=xxx&monthlyAmount=100000
    public static void handleJoin(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        int productId      = (int) HttpUtil.parseLong(p.get("productId"));
        String accountNumber = p.get("accountNumber");
        long monthlyAmount = HttpUtil.parseLong(p.get("monthlyAmount"));

        SavingsProduct product = SavingsStorage.getProduct(productId);
        if (product == null) { HttpUtil.sendText(exchange, 404, "product not found"); return; }

        Account account = AccountStorage.get(accountNumber);
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }
        if (monthlyAmount < product.minMonthlyAmount) {
            HttpUtil.sendText(exchange, 400, "monthlyAmount must be at least " + product.minMonthlyAmount); return;
        }

        Savings savings = SavingsStorage.create(username, productId, accountNumber, monthlyAmount);
        HttpUtil.sendJson(exchange, 201, savings.toJson(product.annualRate, product.months));
    }

    // GET /savings/my
    public static void handleMy(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        List<Savings> list = SavingsStorage.getByUsername(username);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Savings s = list.get(i);
            SavingsProduct pr = SavingsStorage.getProduct(s.productId);
            sb.append(s.toJson(pr != null ? pr.annualRate : 0, pr != null ? pr.months : 0));
            if (i < list.size() - 1) sb.append(",");
        }
        HttpUtil.sendJson(exchange, 200, sb.append("]").toString());
    }

    // POST /savings/deposit  body: savingsId=1
    public static void handleDeposit(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        Savings savings = SavingsStorage.getById(HttpUtil.parseLong(p.get("savingsId")));
        if (savings == null)                   { HttpUtil.sendText(exchange, 404, "savings not found"); return; }
        if (!savings.username.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }
        if (!savings.status.equals("ACTIVE"))  { HttpUtil.sendText(exchange, 400, "savings is not active"); return; }

        Account account = AccountStorage.get(savings.linkedAccountNumber);
        if (account == null) { HttpUtil.sendText(exchange, 404, "linked account not found"); return; }

        boolean insufficient = false;
        long newBalance = 0;
        synchronized (AccountStorage.getLock()) {
            if (account.getBalance() < savings.monthlyAmount) { insufficient = true; }
            else {
                newBalance = account.getBalance() - savings.monthlyAmount;
                account.setBalance(newBalance);
                savings.paidMonths++;
            }
        }
        if (insufficient) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }

        TransactionStorage.save(new Transaction("WITHDRAW", account.accountNumber,
                savings.monthlyAmount, newBalance, "적금 납입"));
        AlertStorage.notify(username, "SAVINGS", "적금 납입 완료: " + savings.monthlyAmount + "원");

        SavingsProduct product = SavingsStorage.getProduct(savings.productId);
        HttpUtil.sendJson(exchange, 200, savings.toJson(
                product != null ? product.annualRate : 0, product != null ? product.months : 0));
    }

    // POST /savings/close  body: savingsId=1
    public static void handleClose(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        Savings savings = SavingsStorage.getById(HttpUtil.parseLong(p.get("savingsId")));
        if (savings == null)                   { HttpUtil.sendText(exchange, 404, "savings not found"); return; }
        if (!savings.username.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }
        if (!savings.status.equals("ACTIVE"))  { HttpUtil.sendText(exchange, 400, "already closed"); return; }

        SavingsProduct product = SavingsStorage.getProduct(savings.productId);
        if (product == null) { HttpUtil.sendText(exchange, 500, "product not found"); return; }

        long principal = savings.getTotalPaid();
        boolean matured = savings.paidMonths >= product.months;
        long interest = Math.round(principal * product.annualRate / 100.0
                * (savings.paidMonths / 12.0) * (matured ? 1.0 : 0.5));
        long payout = principal + interest;

        Account account = AccountStorage.get(savings.linkedAccountNumber);
        if (account == null) { HttpUtil.sendText(exchange, 404, "linked account not found"); return; }

        synchronized (AccountStorage.getLock()) {
            account.setBalance(account.getBalance() + payout);
            savings.status = "CLOSED";
        }
        TransactionStorage.save(new Transaction("DEPOSIT", account.accountNumber, payout,
                account.getBalance(), matured ? "적금 만기" : "적금 중도해지"));
        AlertStorage.notify(username, "SAVINGS",
                (matured ? "적금 만기" : "적금 중도해지") + " 처리. 지급액: " + payout + "원");

        HttpUtil.sendJson(exchange, 200,
                "{\"principal\":" + principal + ",\"interest\":" + interest
              + ",\"payout\":" + payout + ",\"matured\":" + matured + "}");
    }
}
