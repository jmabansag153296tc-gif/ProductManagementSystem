import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
//Basaha lang ang mga comments sa code
//ProductManager Class pang manage sa mga products sa system.
public class ProductManager extends ProductService {
    //ArrayList to store products
    private List <Product> products = new ArrayList<>();

    // Simple file persistence (CSV)
    private final Path storagePath;

    public ProductManager() {
        this(Paths.get("products.csv"));
    }

    public ProductManager(Path storagePath) {
        this.storagePath = storagePath == null ? Paths.get("products.csv") : storagePath;
        loadFromFileSilently();
    }

    public Path getStoragePath() {
        return storagePath;
    }

    // Optional: call this on app exit to make sure latest data is persisted.
    public void flush() {
        saveToFileSilently();
    }

    // Load products from CSV file if present.
    public void loadFromFile() throws IOException {
        products.clear();

        if (!Files.exists(storagePath)) {
            return;
        }

        List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            return;
        }

        HashSet<String> usedIds = new HashSet<>();
        HashSet<String> usedNames = new HashSet<>();

        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            String line = lines.get(lineIndex);
            if (line == null) {
                continue;
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }

            // Header support
            if (lineIndex == 0 && line.toLowerCase(Locale.ROOT).contains("productid") && line.toLowerCase(Locale.ROOT).contains("productname")) {
                continue;
            }

            List<String> cols = parseCsvLine(line);
            // Expected: productId, productName, productPrice, category, stockQuantity, dateAdded
            if (cols.size() < 6) {
                continue;
            }

            String id = safeTrim(cols.get(0));
            String name = safeTrim(cols.get(1));
            String priceText = safeTrim(cols.get(2));
            String category = safeTrim(cols.get(3));
            String stockText = safeTrim(cols.get(4));
            String dateAdded = safeTrim(cols.get(5));

            if (name.isEmpty() || category.isEmpty() || dateAdded.isEmpty()) {
                continue;
            }

            double price;
            int stock;
            try {
                price = Double.parseDouble(priceText);
            } catch (NumberFormatException ex) {
                continue;
            }

            try {
                stock = Integer.parseInt(stockText);
            } catch (NumberFormatException ex) {
                continue;
            }

            if (price < 0 || stock < 0) {
                continue;
            }

            if (id.isEmpty() || !isDigitsOnly(id)) {
                id = generateNextProductId();
            }

            if (usedIds.contains(id.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (usedNames.contains(name.toLowerCase(Locale.ROOT))) {
                continue;
            }

            Product p = new Product(name, id, price, category, stock, dateAdded);
            products.add(p);
            usedIds.add(id.toLowerCase(Locale.ROOT));
            usedNames.add(name.toLowerCase(Locale.ROOT));
        }
    }

    // Save products to CSV file.
    public void saveToFile() throws IOException {
        Path parent = storagePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        List<String> lines = new ArrayList<>();
        lines.add("productId,productName,productPrice,category,stockQuantity,dateAdded");
        for (Product p : products) {
            if (p == null) {
                continue;
            }
            lines.add(
                    csv(p.getProductId()) + "," +
                    csv(p.getProductName()) + "," +
                    csv(Double.toString(p.getProductPrice())) + "," +
                    csv(p.getCategory()) + "," +
                    csv(Integer.toString(p.getStockQuantity())) + "," +
                    csv(p.getDateAdded())
            );
        }

        Path tmp = storagePath.resolveSibling(storagePath.getFileName().toString() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (UnsupportedOperationException ex) {
            Files.move(tmp, storagePath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void loadFromFileSilently() {
        try {
            loadFromFile();
        } catch (IOException ex) {
            System.out.println("Warning: Failed to load products from file: " + ex.getMessage());
        }
    }

    private void saveToFileSilently() {
        try {
            saveToFile();
        } catch (IOException ex) {
            System.out.println("Warning: Failed to save products to file: " + ex.getMessage());
        }
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    // Minimal CSV escaping: quote if needed; escape quotes by doubling.
    private String csv(String value) {
        String v = value == null ? "" : value;
        boolean needsQuotes = v.contains(",") || v.contains("\n") || v.contains("\r") || v.contains("\"");
        if (v.contains("\"")) {
            v = v.replace("\"", "\"\"");
        }
        if (needsQuotes) {
            return "\"" + v + "\"";
        }
        return v;
    }

    // Parse a single CSV line supporting quotes and escaped quotes.
    private List<String> parseCsvLine(String line) {
        ArrayList<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    // Escaped quote
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else {
                if (c == ',') {
                    out.add(cur.toString());
                    cur.setLength(0);
                } else if (c == '"') {
                    inQuotes = true;
                } else {
                    cur.append(c);
                }
            }
        }

        out.add(cur.toString());
        return out;
    }

    //Read-only access for UI/table rendering
    public List<Product> getProducts() {
        return Collections.unmodifiableList(products);
    }

    //Kani nga method kay para i check niya kung naa bay products sa system, gamit ni siya sa viewProduct method para i check niya kung naa bay products before niya i display ang mga products sa system.
    public boolean hasProducts() {
        return !products.isEmpty();
    }
    
    //Adding a product
    @Override
    public void addProduct(Product product) {
        //Kani nga if kay if ang product object kay null, iprint ang error message ug i-return para dili mo crash ang system.
        if (product == null) {
            System.out.println("Invalid product.");
            return;
        }
        //Check if naa empty ba ang productname, category, stock quantity, ug date added. Ang purpose aning mga checks kay para naa tay safety net sa null or empty input gikan sa user.
        String checkName = product.getProductName();
        if (checkName == null || checkName.trim().isEmpty()) {
            System.out.println("Product name cannot be empty.");
            return;
        }

        String checkCategory = product.getCategory() == null ? "" : product.getCategory().trim();
        if (checkCategory.isEmpty()) {
            System.out.println("Category cannot be empty.");
            return;
        }

        if (product.getStockQuantity() < 0) {
            System.out.println("Stock quantity cannot be negative.");
            return;
        }

        String checkDateAdded = product.getDateAdded() == null ? "" : product.getDateAdded().trim();
        if (checkDateAdded.isEmpty()) {
            System.out.println("Date added cannot be empty.");
            return;
        }

        // diria kay mga set methods sa product object para i set niya ang mga values nga gi check niya gikan sa taas, para ma ensure niya nga ang mga values nga gi set sa product kay valid ug dili null or empty.
        product.setCategory(checkCategory);
        product.setDateAdded(checkDateAdded);

        //Method na i check if nag duplicate na ba ang product name
        String normalizedName = checkName.trim();
        for (int i = 0; i < products.size(); i++) {
            Product existing = products.get(i);
            if (existing.getProductName() != null && existing.getProductName().trim().equalsIgnoreCase(normalizedName)) {
                System.out.println("Duplicate detected: Product name already exists.");
                return;
            }
        }

        // Product ID matik na (auto-increment). Dili na nato dawaton ang manual nga ID.
        String checkId = generateNextProductId();
        product.setProductId(checkId);

        //Safety check: i-check kung naay duplicate ID (dapat wala kay generated man).
        for (int i = 0; i < products.size(); i++) {
            Product existing = products.get(i);
            if (existing.getProductId().equalsIgnoreCase(checkId.trim())) {
                System.out.println("Duplicate detected: Product ID already exists.");
                return;
            }
        }

        //kung na check na niya tanan gikan sa taas diha ra niya i add ang product sa list 
        products.add(product);
        saveToFileSilently();
        System.out.println("Product added successfully!");
    }

    //Viewing products
    @Override
    public void viewProduct() {
        //Kani nga if kay gi check ra niya kung walay products sa system
        if (!hasProducts()) {
            System.out.println("No products available.");
            return;
        }
    
        //Kani nga for loop kay para i display niya tanan products nga naa sa system
        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            System.out.println();
            System.out.println("Product Name: " + product.getProductName());
            System.out.println("Product ID: " + product.getProductId());
            System.out.println("Product Price: " + product.getProductPrice());
            System.out.println("Category: " + product.getCategory());
            System.out.println("Stock Quantity: " + product.getStockQuantity());
            System.out.println("Date Added: " + product.getDateAdded());
        }
    }

    //Updating a product
    @Override
    public void updateProduct(String productId, String productName, double productPrice, String category, int stockQuantity, String dateAdded) {
        //Kani nga if kay if ang product ID kay null same concept ra sa addProduct method
        if (productId == null) {
            System.out.println("Product not found!");
            return;
        }
        //Ang purpose aning mga variable na gi declare diria kay safety net natu para dili mo crash ang system kung naay null or empty input gikan sa user.
        String id = productId.trim();

        if (id.isEmpty()) {
            System.out.println("Product ID cannot be empty.");
            return;
        }

        //Ang purpose aning if para i check niya ang product ID na dapat numbers lang ang i input sa user.
        if (!isDigitsOnly(id)) {
            System.out.println("Product ID must contain numbers only.");
            return;
        }
        String name;
        if (productName == null) {
            name = "";
        } else {
            name = productName.trim();
        }

        //Condition na i check kung empty ba ang name
        if (name.isEmpty()) {
            System.out.println("Product name cannot be empty.");
            return;
        }

        String checkCategory = category == null ? "" : category.trim();
        if (checkCategory.isEmpty()) {
            System.out.println("Category cannot be empty.");
            return;
        }

        if (stockQuantity < 0) {
            System.out.println("Stock quantity cannot be negative.");
            return;
        }

        String checkDateAdded = dateAdded == null ? "" : dateAdded.trim();
        if (checkDateAdded.isEmpty()) {
            System.out.println("Date added cannot be empty.");
            return;
        }

        //Duplicate name check (exclude the product being updated)
        for (int i = 0; i < products.size(); i++) {
            Product existing = products.get(i);
            if (existing.getProductId() != null && existing.getProductId().equalsIgnoreCase(id)) {
                continue;
            }
            if (existing.getProductName() != null && existing.getProductName().trim().equalsIgnoreCase(name)) {
                System.out.println("Duplicate detected: Product name already exists.");
                return;
            }
        }

        //Loop para i check niya ang product ID kung naa ba siya sa system, kung naa siya i update niya ang name ug price sa product
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getProductId().equalsIgnoreCase(id)) {
                products.get(i).setProductName(name);
                products.get(i).setProductPrice(productPrice);
                products.get(i).setCategory(checkCategory);
                products.get(i).setStockQuantity(stockQuantity);
                products.get(i).setDateAdded(checkDateAdded);
                saveToFileSilently();
                System.out.println("Product updated successfully!");
                return;
            }
        }
        System.out.println("Product not found!");
    }

    //Deleting a product
    @Override
    public void deleteProduct(String productId) {
        //Ang if diria kay para i check niya kung ang product ID kay null, same concept ra gihapon sa addProduct method
        if (productId == null) {
            System.out.println("Product not found!");
            return;
        }
        //Same concept gihapon sa updateProduct method, ang purpose aning variable kay para naa tay safety net sa null or empty input gikan sa user
        String id = productId.trim();

        if (id.isEmpty()) {
            System.out.println("Product ID cannot be empty.");
            return;
        }

        if (!isDigitsOnly(id)) {
            System.out.println("Product ID must contain numbers only.");
            return;
        }

        //Same loop sa updateProduct method, pero instead nga i update niya ang product kay i remove niya siya sa list kung match ang product ID
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getProductId().equalsIgnoreCase(id)) {
                products.remove(i);
                saveToFileSilently();
                System.out.println("Product deleted successfully!");
                return;
            }
        }
        System.out.println("Product not found!");
    }

    // Public helper para sa UI kuhaon ang next Product ID.
    // Logic niya kay pili-on nato ang pinaka-gamay nga missing positive ID.
    // kuntahay naa ang 2 pero gi-delete ang 1, ang next ID kay 1.
    // kung ang existing IDs naay leading zeros (001), i-keep ang padding kung posible.
    public String getNextProductId() {
        return generateNextProductId();
    }

    //Method para mag generate sa next product ID, ang logic niya kay pili-on nato ang pinaka-gamay nga missing positive ID, kung naa ang 2 pero gi-delete ang 1, ang next ID kay 1, kung ang existing IDs naay leading zeros (001), i-keep ang padding kung posible.
    private String generateNextProductId() {
        int maxLen = 0;
        HashSet<Long> used = new HashSet<>();

        for (Product p : products) {
            if (p == null) {
                continue;
            }
            String id = p.getProductId();
            if (id == null) {
                continue;
            }
            id = id.trim();
            if (id.isEmpty()) {
                continue;
            }
            if (!isDigitsOnly(id)) {
                continue;
            }

            if (id.length() > maxLen) {
                maxLen = id.length();
            }

            try {
                used.add(Long.parseLong(id));
            } catch (NumberFormatException ignored) {
                // If ever the number is too large for long, we just ignore it.
            }
        }

        //Sugod siya sa 1 then i-check niya kung naa ba siya sa set nga used, kung naa siya mag increment siya hangtod makakita siya og number nga wala pa gigamit, mao na ang next ID.
        long next = 1;
        while (used.contains(next)) {
            next++;
        }

        //Kuan rani gi convert niya ang next nga number sa string para ma return niya siya as the next product ID.
        String nextStr = Long.toString(next);

        // Keep leading-zero style if existing IDs used it (e.g. 001 -> 002).
        if (maxLen > 0 && nextStr.length() < maxLen) {
            StringBuilder sb = new StringBuilder(maxLen);
            for (int i = nextStr.length(); i < maxLen; i++) {
                sb.append('0');
            }
            sb.append(nextStr);
            return sb.toString();
        }

        return nextStr;
    }

    //Method para i-check niya kung ang string kay digits lang ba, ang purpose aning method kay para i-validate niya ang product ID nga dapat numbers lang ang i input sa user.
    private boolean isDigitsOnly(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

}
