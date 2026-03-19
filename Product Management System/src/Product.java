//Product class mao ni nag represent sa mga products sa system
public class Product {
    private String productName;
    private String productId;
    private double productPrice;
    private String category;
    private int stockQuantity;
    private String dateAdded;
    
    //Constructor sa Product class
    public Product (String productName, String productId, double productPrice) {
        this(productName, productId, productPrice, "", 0, "");
    }

    //Constructor with extra fields
    public Product(String productName, String productId, double productPrice, String category, int stockQuantity, String dateAdded) {
        this.productName = productName;
        this.productId = productId;
        this.productPrice = productPrice;
        this.category = category;
        this.stockQuantity = stockQuantity;
        this.dateAdded = dateAdded;
    }
    //Getter Methods
    public String getProductName() {
        return productName;
    }
    public String getProductId() {
        return productId;
    }
    public double getProductPrice() {
        return productPrice;
    }

    public String getCategory() {
        return category;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public String getDateAdded() {
        return dateAdded;
    }

    //Setter Methods
    public void setProductName(String productName) {
        this.productName = productName;
    }
    public void setProductId(String productId) {
        this.productId = productId;
    } 
    public void setProductPrice(double productPrice) {
        this.productPrice = productPrice;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public void setDateAdded(String dateAdded) {
        this.dateAdded = dateAdded;
    }
}
