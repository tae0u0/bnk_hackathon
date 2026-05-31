package storage;

import model.QrCode;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public class QrStorage {
    private static final Map<String, QrCode> codes  = new ConcurrentHashMap<>();
    private static final String              CHARS  = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final Random              random = new Random();

    public static QrCode create(String toAccount, long amount, String memo, String createdBy) {
        String code = generateCode();
        QrCode qr = new QrCode(code, toAccount, amount, memo, createdBy);
        codes.put(code, qr);
        return qr;
    }

    public static QrCode get(String code) { return codes.get(code); }

    private static String generateCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        return sb.toString();
    }
}
