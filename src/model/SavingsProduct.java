package model;

public class SavingsProduct {
    public final int id;
    public final String name;
    public final double annualRate;
    public final int months;
    public final long minMonthlyAmount;

    public SavingsProduct(int id, String name, double annualRate, int months, long minMonthlyAmount) {
        this.id = id;
        this.name = name;
        this.annualRate = annualRate;
        this.months = months;
        this.minMonthlyAmount = minMonthlyAmount;
    }

    public String toJson() {
        return "{\"id\":" + id + ","
             + "\"name\":\"" + name + "\","
             + "\"annualRate\":" + annualRate + ","
             + "\"months\":" + months + ","
             + "\"minMonthlyAmount\":" + minMonthlyAmount + "}";
    }
}
