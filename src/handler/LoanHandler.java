package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Account;
import model.Loan;
import model.LoanProduct;
import model.Transaction;
import storage.AccountStorage;
import storage.AlertStorage;
import storage.LoanStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class LoanHandler {

    // GET /loan/products
    public static void handleProducts(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        List<LoanProduct> products = LoanStorage.getProducts();
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(products.stream().map(LoanProduct::toJson).toArray(String[]::new)));
    }

    // POST /loan/apply  body: productId=1&amount=1000000&months=12&accountNumber=xxx
    public static void handleApply(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        int productId    = (int) HttpUtil.parseLong(p.get("productId"));
        long amount      = HttpUtil.parseLong(p.get("amount"));
        String accountNumber = p.get("accountNumber");

        LoanProduct product = LoanStorage.getProduct(productId);
        if (product == null) { HttpUtil.sendText(exchange, 404, "product not found"); return; }
        if (amount <= 0 || amount > product.maxAmount) {
            HttpUtil.sendText(exchange, 400, "amount out of range (max: " + product.maxAmount + ")"); return;
        }
        String monthsStr = p.get("months");
        int months = (monthsStr != null && !monthsStr.isBlank())
                ? (int) HttpUtil.parseLong(monthsStr) : product.maxMonths;
        if (months <= 0 || months > product.maxMonths) {
            HttpUtil.sendText(exchange, 400, "months out of range (max: " + product.maxMonths + ")"); return;
        }

        if (!LoanStorage.getActiveByUsername(username).isEmpty()) {
            HttpUtil.sendJson(exchange, 200, "{\"result\":\"REJECTED\",\"reason\":\"existing active loan\"}"); return;
        }
        if (AccountStorage.getTotalBalance(username) * 3 < amount) {
            HttpUtil.sendJson(exchange, 200,
                    "{\"result\":\"REJECTED\",\"reason\":\"insufficient asset (need balance >= " + (amount / 3) + ")\"}");
            return;
        }

        long monthly = calcMonthlyPayment(amount, product.annualRate, months);
        Loan loan = LoanStorage.create(new Loan(username, productId, amount, monthly, months));

        if (accountNumber != null) {
            Account account = AccountStorage.get(accountNumber);
            if (account != null && account.ownerUsername.equals(username)) {
                synchronized (AccountStorage.getLock()) {
                    account.setBalance(account.getBalance() + amount);
                }
                TransactionStorage.save(new Transaction("DEPOSIT", accountNumber, amount,
                        account.getBalance(), "대출 실행"));
            }
        }

        AlertStorage.notify(username, "LOAN", "대출 심사 결과: 승인. " + amount + "원");
        HttpUtil.sendJson(exchange, 201, "{\"result\":\"APPROVED\"," + loan.toJson().substring(1));
    }

    // GET /loan/my
    public static void handleMy(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        List<Loan> loans = LoanStorage.getActiveByUsername(username);
        HttpUtil.sendJson(exchange, 200,
                HttpUtil.toJsonArray(loans.stream().map(Loan::toJson).toArray(String[]::new)));
    }

    // POST /loan/repay  body: loanId=1&amount=100000&accountNumber=xxx
    public static void handleRepay(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isPost(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        Map<String, String> p = HttpUtil.parseBody(exchange);
        Loan loan = LoanStorage.getById(HttpUtil.parseLong(p.get("loanId")));
        if (loan == null)                    { HttpUtil.sendText(exchange, 404, "loan not found"); return; }
        if (!loan.username.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }
        if (!loan.status.equals("ACTIVE"))   { HttpUtil.sendText(exchange, 400, "loan already repaid"); return; }

        long amount = HttpUtil.parseLong(p.get("amount"));
        if (amount <= 0) { HttpUtil.sendText(exchange, 400, "amount must be positive"); return; }

        Account account = AccountStorage.get(p.get("accountNumber"));
        if (account == null) { HttpUtil.sendText(exchange, 404, "account not found"); return; }
        if (!account.ownerUsername.equals(username)) { HttpUtil.sendText(exchange, 403, "forbidden"); return; }

        long repayAmount = Math.min(amount, loan.remaining);
        boolean insufficient = false;
        long newBalance = 0;
        synchronized (AccountStorage.getLock()) {
            if (account.getBalance() < repayAmount) { insufficient = true; }
            else {
                newBalance = account.getBalance() - repayAmount;
                account.setBalance(newBalance);
                loan.remaining -= repayAmount;
                if (loan.remaining <= 0) loan.status = "REPAID";
            }
        }
        if (insufficient) { HttpUtil.sendText(exchange, 400, "insufficient balance"); return; }

        TransactionStorage.save(new Transaction("WITHDRAW", account.accountNumber, repayAmount, newBalance, "대출 상환"));
        AlertStorage.notify(username, "LOAN", "대출 상환: " + repayAmount + "원. 잔여: " + loan.remaining + "원");

        HttpUtil.sendJson(exchange, 200,
                "{\"repaid\":" + repayAmount + ",\"remaining\":" + loan.remaining
              + ",\"status\":\"" + loan.status + "\"}");
    }

    private static long calcMonthlyPayment(long principal, double annualRate, int months) {
        double r = annualRate / 12.0 / 100.0;
        if (r == 0) return principal / months;
        double factor = Math.pow(1 + r, months);
        return Math.round(principal * r * factor / (factor - 1));
    }
}
