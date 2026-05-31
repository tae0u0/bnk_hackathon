package model;

public class QrCode {
    public final String code;
    public final String toAccount;
    public final long amount;
    public final String memo;
    public final String createdBy;
    public final long expiredAt;
    public boolean used;

    public QrCode(String code, String toAccount, long amount, String memo, String createdBy) {
        this.code = code;
        this.toAccount = toAccount;
        this.amount = amount;
        this.memo = memo != null ? memo : "";
        this.createdBy = createdBy;
        this.expiredAt = System.currentTimeMillis() + 5 * 60 * 1000L;
        this.used = false;
    }

    public boolean isExpired() { return System.currentTimeMillis() > expiredAt; }

    public String toJson() {
        return "{\"code\":\"" + code + "\","
             + "\"toAccount\":\"" + toAccount + "\","
             + "\"amount\":" + amount + ","
             + "\"memo\":\"" + memo.replace("\"", "\\\"") + "\","
             + "\"createdBy\":\"" + createdBy + "\","
             + "\"expiredAt\":" + expiredAt + ","
             + "\"used\":" + used + "}";
    }
}
