package storage;

import model.Savings;
import model.SavingsProduct;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class SavingsStorage {
    private static final Map<Integer, SavingsProduct> products   = new ConcurrentHashMap<>();
    private static final List<Savings>                savingsList = new CopyOnWriteArrayList<>();

    static {
        products.put(1, new SavingsProduct(1, "자유적금",     3.5, 12, 10_000));
        products.put(2, new SavingsProduct(2, "목돈마련적금", 4.2, 24, 30_000));
        products.put(3, new SavingsProduct(3, "청년우대적금", 5.0, 36, 50_000));
    }

    public static List<SavingsProduct> getProducts()     { return List.copyOf(products.values()); }
    public static SavingsProduct getProduct(int id)      { return products.get(id); }

    public static Savings create(String username, int productId, String linkedAccount, long monthlyAmount) {
        Savings s = new Savings(username, productId, linkedAccount, monthlyAmount);
        savingsList.add(s);
        return s;
    }

    public static Savings getById(long id) {
        return savingsList.stream().filter(s -> s.id == id).findFirst().orElse(null);
    }

    public static List<Savings> getByUsername(String username) {
        return savingsList.stream()
                .filter(s -> s.username.equals(username))
                .collect(Collectors.toList());
    }
}
