package model;

import java.util.concurrent.atomic.AtomicLong;

public class Loan {
    private static final AtomicLong counter = new AtomicLong(1);

    public final long id;
    public final String username;
    public final int productId;
    public final long principal;
    public long remaining;
    public final long monthlyPayment;
    public final int months;
    public String status;
    public final long startAt;

    public Loan(String username, int productId, long principal, long monthlyPayment, int months) {
        this.id = counter.getAndIncrement();
        this.username = username;
        this.productId = productId;
        this.principal = principal;
        this.remaining = principal;
        this.monthlyPayment = monthlyPayment;
        this.months = months;
        this.status = "ACTIVE";
        this.startAt = System.currentTimeMillis();
    }

    public String toJson() {
        return "{\"id\":" + id + ","
             + "\"productId\":" + productId + ","
             + "\"principal\":" + principal + ","
             + "\"remaining\":" + remaining + ","
             + "\"monthlyPayment\":" + monthlyPayment + ","
             + "\"months\":" + months + ","
             + "\"status\":\"" + status + "\","
             + "\"startAt\":" + startAt + "}";
    }
}
