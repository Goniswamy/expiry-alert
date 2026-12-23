import java.time.LocalDate;

public class Product {
    private int id;
    private String name;
    private String category;
    private LocalDate expiryDate;

    public Product(int id, String name, String category, LocalDate expiryDate) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.expiryDate = expiryDate;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}