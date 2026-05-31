package handler;

import com.sun.net.httpserver.HttpExchange;
import model.Transaction;
import storage.AccountStorage;
import storage.TransactionStorage;
import util.HttpUtil;

import java.io.IOException;
import java.util.*;

public class StatsHandler {

    // GET /stats/monthly?year=2026
    // Response: [{month:1, totalIncome:..., totalExpense:...}, ...]
    public static void handleMonthly(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String yearStr = HttpUtil.queryParam(exchange, "year");
        int year = (yearStr != null) ? (int) HttpUtil.parseLong(yearStr) : Calendar.getInstance().get(Calendar.YEAR);

        List<String> accountNumbers = AccountStorage.getAccountNumbers(username);

        StringBuilder sb = new StringBuilder("[");
        for (int m = 1; m <= 12; m++) {
            long[] range = monthRange(String.format("%04d%02d", year, m));
            long totalIn = 0, totalOut = 0;
            for (String acn : accountNumbers) {
                List<Transaction> txs = TransactionStorage.getFiltered(acn, null, range[0], range[1], 0, 0);
                totalIn  += txs.stream().filter(t -> isInflow(t.type)).mapToLong(t -> t.amount).sum();
                totalOut += txs.stream().filter(t -> isOutflow(t.type)).mapToLong(t -> t.amount).sum();
            }
            if (m > 1) sb.append(",");
            sb.append("{\"month\":").append(m)
              .append(",\"totalIncome\":").append(totalIn)
              .append(",\"totalExpense\":").append(totalOut).append("}");
        }
        HttpUtil.sendJson(exchange, 200, sb.append("]").toString());
    }

    // GET /stats/daily?year=2026&month=5
    // Response: [{day:1, totalIncome:..., totalExpense:...}, ...]
    public static void handleDaily(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String yearStr  = HttpUtil.queryParam(exchange, "year");
        String monthStr = HttpUtil.queryParam(exchange, "month");
        int year  = (yearStr  != null) ? (int) HttpUtil.parseLong(yearStr)  : Calendar.getInstance().get(Calendar.YEAR);
        int month = (monthStr != null) ? (int) HttpUtil.parseLong(monthStr) : Calendar.getInstance().get(Calendar.MONTH) + 1;

        List<String> accountNumbers = AccountStorage.getAccountNumbers(username);
        long[] range = monthRange(String.format("%04d%02d", year, month));

        Map<Integer, long[]> daily = new TreeMap<>();
        Calendar cal = Calendar.getInstance();
        for (String acn : accountNumbers) {
            for (Transaction tx : TransactionStorage.getFiltered(acn, null, range[0], range[1], 0, 0)) {
                cal.setTimeInMillis(tx.createdAt);
                int day = cal.get(Calendar.DAY_OF_MONTH);
                long[] sums = daily.computeIfAbsent(day, k -> new long[]{0, 0});
                if (isInflow(tx.type))  sums[0] += tx.amount;
                if (isOutflow(tx.type)) sums[1] += tx.amount;
            }
        }

        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<Integer, long[]> e : daily.entrySet()) {
            if (!first) sb.append(","); first = false;
            sb.append("{\"day\":").append(e.getKey())
              .append(",\"totalIncome\":").append(e.getValue()[0])
              .append(",\"totalExpense\":").append(e.getValue()[1]).append("}");
        }
        HttpUtil.sendJson(exchange, 200, sb.append("]").toString());
    }

    // GET /stats/summary?year=2026&month=5
    // Response: {totalIncome, totalExpense, totalTransfer, count}
    public static void handleSummary(HttpExchange exchange) throws IOException {
        if (!HttpUtil.isGet(exchange)) return;
        String username = HttpUtil.auth(exchange);
        if (username == null) return;

        String yearStr  = HttpUtil.queryParam(exchange, "year");
        String monthStr = HttpUtil.queryParam(exchange, "month");
        int year  = (yearStr  != null) ? (int) HttpUtil.parseLong(yearStr)  : Calendar.getInstance().get(Calendar.YEAR);
        int month = (monthStr != null) ? (int) HttpUtil.parseLong(monthStr) : Calendar.getInstance().get(Calendar.MONTH) + 1;

        List<String> accountNumbers = AccountStorage.getAccountNumbers(username);
        long[] range = monthRange(String.format("%04d%02d", year, month));

        long totalIn = 0, totalOut = 0, totalTransfer = 0;
        int count = 0;
        for (String acn : accountNumbers) {
            List<Transaction> txs = TransactionStorage.getFiltered(acn, null, range[0], range[1], 0, 0);
            for (Transaction tx : txs) {
                if (isInflow(tx.type))           totalIn       += tx.amount;
                if (isOutflow(tx.type))          totalOut      += tx.amount;
                if (isTransfer(tx.type))         totalTransfer += tx.amount;
                count++;
            }
        }

        HttpUtil.sendJson(exchange, 200,
                "{\"totalIncome\":"   + totalIn
              + ",\"totalExpense\":"  + totalOut
              + ",\"totalTransfer\":" + totalTransfer
              + ",\"count\":"         + count + "}");
    }

    private static boolean isInflow(String type)    { return type.equals("DEPOSIT")  || type.equals("TRANSFER_IN"); }
    private static boolean isOutflow(String type)   { return type.equals("WITHDRAW") || type.equals("TRANSFER_OUT") || type.equals("EXCHANGE"); }
    private static boolean isTransfer(String type)  { return type.equals("TRANSFER_IN") || type.equals("TRANSFER_OUT"); }

    private static long[] monthRange(String yyyyMM) {
        int year  = Integer.parseInt(yyyyMM.substring(0, 4));
        int month = Integer.parseInt(yyyyMM.substring(4, 6));
        Calendar s = Calendar.getInstance();
        s.set(year, month - 1, 1, 0, 0, 0); s.set(Calendar.MILLISECOND, 0);
        Calendar e = Calendar.getInstance();
        e.set(year, month - 1, s.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59);
        e.set(Calendar.MILLISECOND, 999);
        return new long[]{s.getTimeInMillis(), e.getTimeInMillis()};
    }
}
