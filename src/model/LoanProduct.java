package model;

public class LoanProduct {
    public final int id;
    public final String name;
    public final double annualRate;
    public final long maxAmount;
    public final int maxMonths;

    public LoanProduct(int id, String name, double annualRate, long maxAmount, int maxMonths) {
        this.id = id;
        this.name = name;
        this.annualRate = annualRate;
        this.maxAmount = maxAmount;
        this.maxMonths = maxMonths;
    }

    public String toJson() {
        return "{\"id\":" + id + ","
             + "\"name\":\"" + name + "\","
             + "\"annualRate\":" + annualRate + ","
             + "\"maxAmount\":" + maxAmount + ","
             + "\"maxMonths\":" + maxMonths + "}";
    }
}
