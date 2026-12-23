import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class ExpiryManager {
    private ArrayList<Product> products = new ArrayList<>();
    private int nextId = 1;

    // Constructor adds sample items so the dashboard is not empty during your presentation
    public ExpiryManager() {
        LocalDate today = LocalDate.now();
        products.add(new Product(nextId++, "Amul Gold Milk", "Food", today.plusDays(2)));
        products.add(new Product(nextId++, "Paracetamol 500mg", "Medicine", today.plusDays(45)));
        products.add(new Product(nextId++, "Whole Wheat Bread", "Food", today.minusDays(1)));
        products.add(new Product(nextId++, "Dishwash Liquid", "Household", today.plusDays(120)));
    }

    // Add Product with exception handling for invalid date format
    public String addProduct(String name, String category, String dateInput) {
        if (name == null || name.trim().isEmpty()) {
            return "Product name cannot be empty.";
        }
        try {
            LocalDate expiryDate = LocalDate.parse(dateInput);
            Product p = new Product(nextId, name.trim(), category, expiryDate);
            products.add(p);
            nextId++;
            return "OK";
        } catch (DateTimeParseException e) {
            return "Invalid date format! Please use YYYY-MM-DD.";
        }
    }

    // Delete Product by ID
    public boolean deleteProduct(int deleteId) {
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getId() == deleteId) {
                products.remove(i);
                return true;
            }
        }
        return false;
    }

    // Build JSON array of all products with calculated expiry status
    public String getProductsAsJson() {
        LocalDate today = LocalDate.now();
        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            long daysLeft = ChronoUnit.DAYS.between(today, p.getExpiryDate());
            String status;

            if (daysLeft < 0) {
                status = "Expired";
            } else if (daysLeft <= 7) {
                status = "Expiring Soon";
            } else {
                status = "Safe";
            }

            json.append("{")
                .append("\"id\":").append(p.getId()).append(",")
                .append("\"name\":\"").append(escape(p.getName())).append("\",")
                .append("\"category\":\"").append(escape(p.getCategory())).append("\",")
                .append("\"expiryDate\":\"").append(p.getExpiryDate()).append("\",")
                .append("\"daysLeft\":").append(daysLeft).append(",")
                .append("\"status\":\"").append(status).append("\"")
                .append("}");

            if (i < products.size() - 1) {
                json.append(",");
            }
        }

        json.append("]");
        return json.toString();
    }

    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}