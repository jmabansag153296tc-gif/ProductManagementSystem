//ProductService abstract class diria gi define ang mga methods nga kailangan sa ProductManager nga class
public abstract class ProductService {
    
    public abstract void addProduct(Product product);

    public abstract void viewProduct();

    public abstract void updateProduct(String productId, String productName, double productPrice, String category, int stockQuantity, String dateAdded);

    public abstract void deleteProduct(String productId);


}
