package storage;

import model.Loan;
import model.LoanProduct;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class LoanStorage {
    private static final Map<Integer, LoanProduct> products = new ConcurrentHashMap<>();
    private static final List<Loan>                loans    = new CopyOnWriteArrayList<>();

    static {
        products.put(1, new LoanProduct(1, "일반신용대출",   5.5,  30_000_000L, 36));
        products.put(2, new LoanProduct(2, "직장인대출",     4.2,  50_000_000L, 60));
        products.put(3, new LoanProduct(3, "소액비상금대출", 7.9,   3_000_000L, 12));
    }

    public static List<LoanProduct> getProducts() { return List.copyOf(products.values()); }
    public static LoanProduct getProduct(int id)  { return products.get(id); }

    public static Loan create(Loan loan) { loans.add(loan); return loan; }

    public static Loan getById(long id) {
        return loans.stream().filter(l -> l.id == id).findFirst().orElse(null);
    }

    public static List<Loan> getActiveByUsername(String username) {
        return loans.stream()
                .filter(l -> l.username.equals(username) && l.status.equals("ACTIVE"))
                .collect(Collectors.toList());
    }
}
