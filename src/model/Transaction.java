package model;

import java.util.concurrent.atomic.AtomicLong;

public class Transaction {
    private static final AtomicLong counter = new AtomicLong(1);

    public final long id;
    public final String type;
    public final String accountNumber;
    public final long amount;
    public final long balanceAfter;
    public final String memo;
    public final long createdAt;

    public Transaction(String type, String accountNumber, long amount, long balanceAfter, String memo) {
        this.id = counter.getAndIncrement();
        this.type = type;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.memo = memo != null ? memo : "";
        this.createdAt = System.currentTimeMillis();
    }

    public String toJson() {
        return "{\"id\":" + id + ","
             + "\"type\":\"" + type + "\","
             + "\"accountNumber\":\"" + accountNumber + "\","
             + "\"amount\":" + amount + ","
             + "\"balanceAfter\":" + balanceAfter + ","
             + "\"memo\":\"" + memo.replace("\"", "\\\"") + "\","
             + "\"createdAt\":" + createdAt + "}";
    }
}
