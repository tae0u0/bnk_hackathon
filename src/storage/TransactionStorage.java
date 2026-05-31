package storage;

import model.Transaction;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class TransactionStorage {
    private static final List<Transaction> transactions = new CopyOnWriteArrayList<>();

    public static void save(Transaction tx) { transactions.add(tx); }

    public static List<Transaction> getFiltered(
            String accountNumber, String type, Long from, Long to, int offset, int limit) {
        return transactions.stream()
                .filter(t -> t.accountNumber.equals(accountNumber))
                .filter(t -> type == null || t.type.equalsIgnoreCase(type))
                .filter(t -> from == null || t.createdAt >= from)
                .filter(t -> to == null || t.createdAt <= to)
                .sorted((a, b) -> Long.compare(b.createdAt, a.createdAt))
                .skip(offset)
                .limit(limit > 0 ? limit : Long.MAX_VALUE)
                .collect(Collectors.toList());
    }

    public static List<Transaction> getByAccount(String accountNumber) {
        return getFiltered(accountNumber, null, null, null, 0, 0);
    }
}
