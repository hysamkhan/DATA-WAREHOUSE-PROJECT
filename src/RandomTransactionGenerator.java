import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Random;

public class RandomTransactionGenerator {

    // Database credentials
    private static final String DB_URL = "jdbc:mysql://localhost:3306/Transactions_Database";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "hysam123";

    public static void main(String[] args) {
        // Range of product IDs and customer IDs based on your sample data
        final int MIN_PRODUCT_ID = 1; // Minimum product ID
        final int MAX_PRODUCT_ID = 5; // Maximum product ID
        final int MIN_CUSTOMER_ID = 1; // Minimum customer ID
        final int MAX_CUSTOMER_ID = 6; // Maximum customer ID
        final int MIN_QUANTITY = 1; // Minimum quantity per transaction
        final int MAX_QUANTITY = 10; // Maximum quantity per transaction

        Random random = new Random();
        int currentOrderId = getMaxOrderId() + 1; // Start with the next available order ID

        try (Connection connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            System.out.println("Connected to the database. Generating transactions...");

            String insertQuery = "INSERT INTO transactions_data (order_id, order_date, product_id, customer_id, quantity) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement preparedStatement = connection.prepareStatement(insertQuery);

            // Generate transactions indefinitely until stopped
            while (true) {
                // Generate random values for transaction
                String orderDate = getRandomDate(random); // Random date in the format 'YYYY-MM-DD'
                int productId = random.nextInt(MAX_PRODUCT_ID - MIN_PRODUCT_ID + 1) + MIN_PRODUCT_ID;
                int customerId = random.nextInt(MAX_CUSTOMER_ID - MIN_CUSTOMER_ID + 1) + MIN_CUSTOMER_ID;
                int quantity = random.nextInt(MAX_QUANTITY - MIN_QUANTITY + 1) + MIN_QUANTITY;

                // Insert transaction into database
                preparedStatement.setInt(1, currentOrderId++);
                preparedStatement.setString(2, orderDate);
                preparedStatement.setInt(3, productId);
                preparedStatement.setInt(4, customerId);
                preparedStatement.setInt(5, quantity);

                int rowsInserted = preparedStatement.executeUpdate();
                if (rowsInserted > 0) {
                    System.out.printf("Inserted transaction: OrderID=%d, Date=%s, ProductID=%d, CustomerID=%d, Quantity=%d%n",
                            currentOrderId - 1, orderDate, productId, customerId, quantity);
                }

                // Sleep for a short time to simulate real-time data generation (adjust as needed)
                Thread.sleep(1000); // 1 second delay between transactions
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Transaction generation interrupted. Exiting...");
        }
    }

    // Helper method to get the maximum existing order_id in the database
    private static int getMaxOrderId() {
        int maxOrderId = 0;
        try (Connection connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement preparedStatement = connection.prepareStatement("SELECT MAX(order_id) FROM transactions_data");
             ResultSet resultSet = preparedStatement.executeQuery()) {

            if (resultSet.next()) {
                maxOrderId = resultSet.getInt(1); // Get the maximum order_id
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return maxOrderId;
    }

    // Helper method to generate a random date in the range 2019-2023
    private static String getRandomDate(Random random) {
        int year = random.nextInt(2023 - 2015 + 1) + 2015; // Random year between 2019 and 2023
        int month = random.nextInt(12) + 1; // Random month between 1 and 12
        int day = random.nextInt(28) + 1; // Random day (assuming 28 days for simplicity)
        return String.format("%04d-%02d-%02d", year, month, day);
    }
}