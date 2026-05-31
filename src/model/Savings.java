package model;

import java.util.concurrent.atomic.AtomicLong;

public class Savings {
    private static final AtomicLong counter = new AtomicLong(1);

    public final long id;
    public final String username;
    public final int productId;
    public final String linkedAccountNumber;
    public final long monthlyAmount;
    public int paidMonths;
    public String status;
    public final long startAt;

    public Savings(String username, int productId, String linkedAccountNumber, long monthlyAmount) {
        this.id = counter.getAndIncrement();
        this.username = username;
        this.productId = productId;
        this.linkedAccountNumber = linkedAccountNumber;
        this.monthlyAmount = monthlyAmount;
        this.paidMonths = 0;
        this.status = "ACTIVE";
        this.startAt = System.currentTimeMillis();
    }

    public synchronized long getTotalPaid() { return monthlyAmount * paidMonths; }

    public String toJson(double annualRate, int totalMonths) {
        long totalPaid = getTotalPaid();
        long expectedInterest = Math.round(totalPaid * annualRate / 100.0 * totalMonths / 12.0);
        return "{\"id\":" + id + ","
             + "\"productId\":" + productId + ","
             + "\"linkedAccountNumber\":\"" + linkedAccountNumber + "\","
             + "\"monthlyAmount\":" + monthlyAmount + ","
             + "\"paidMonths\":" + paidMonths + ","
             + "\"totalPaid\":" + totalPaid + ","
             + "\"expectedMaturityAmount\":" + (totalPaid + expectedInterest) + ","
             + "\"status\":\"" + status + "\","
             + "\"startAt\":" + startAt + "}";
    }
}
