package model;

public class Account {
    public final String accountNumber;
    public final String ownerUsername;
    public final String type;
    private long balance;
    public final long createdAt;

    public Account(String accountNumber, String ownerUsername, String type) {
        this.accountNumber = accountNumber;
        this.ownerUsername = ownerUsername;
        this.type = type;
        this.balance = 0L;
        this.createdAt = System.currentTimeMillis();
    }

    public synchronized long getBalance() { return balance; }
    public synchronized void setBalance(long b) { this.balance = b; }

    public String toJson() {
        return "{\"accountNumber\":\"" + accountNumber + "\","
             + "\"ownerUsername\":\"" + ownerUsername + "\","
             + "\"type\":\"" + type + "\","
             + "\"balance\":" + balance + ","
             + "\"createdAt\":" + createdAt + "}";
    }
}
