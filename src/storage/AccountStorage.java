package storage;

import model.Account;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AccountStorage {
    private static final Map<String, Account> accounts = new ConcurrentHashMap<>();
    private static final Object lock = new Object();

    public static Account create(String ownerUsername, String type) {
        String number = generateAccountNumber();
        Account account = new Account(number, ownerUsername, type);
        accounts.put(number, account);
        return account;
    }

    public static Account get(String accountNumber) { return accounts.get(accountNumber); }

    public static List<Account> getByUsername(String username) {
        List<Account> result = new ArrayList<>();
        for (Account a : accounts.values()) {
            if (a.ownerUsername.equals(username)) result.add(a);
        }
        return result;
    }

    public static List<String> getAccountNumbers(String username) {
        List<String> result = new ArrayList<>();
        for (Account a : accounts.values()) {
            if (a.ownerUsername.equals(username)) result.add(a.accountNumber);
        }
        return result;
    }

    public static long getTotalBalance(String username) {
        return getByUsername(username).stream().mapToLong(Account::getBalance).sum();
    }

    public static Object getLock() { return lock; }

    private static String generateAccountNumber() {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        long num = Long.parseUnsignedLong(uuid.substring(0, 15), 16) % 10_000_000_000L;
        return String.format("%010d", Math.abs(num));
    }
}
