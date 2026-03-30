import java.math.BigDecimal;
import java.sql.*;
import java.sql.Date;

import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.Scanner;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class MeshJoinETL {

    // Database URLs
    private static final String URL_MASTER_DB = "jdbc:mysql://localhost:3306/MASTER_DATABASE";
    private static final String URL_TRANSACTIONS_DB = "jdbc:mysql://localhost:3306/Transactions_Database";
    private static final String URL_STAR_SCHEMA_DB = "jdbc:mysql://localhost:3306/hysam_metro";

    // Queue for holding chunks of product data (disk buffer simulation)
    private static final Queue<List<Product>> productQueue = new LinkedList<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Prompt for MySQL credentials
        System.out.print("Enter MySQL Username: ");
        String username = scanner.nextLine();

        System.out.print("Enter MySQL Password: ");
        String password = scanner.nextLine();

        try (
                Connection masterDbConn = DriverManager.getConnection(URL_MASTER_DB, username, password);
                Connection transactionsDbConn = DriverManager.getConnection(URL_TRANSACTIONS_DB, username, password);
                Connection starSchemaDbConn = DriverManager.getConnection(URL_STAR_SCHEMA_DB, username, password)
        ) {
            System.out.println("Connected to databases successfully!");

            // Load Products into Disk Buffer (Queue)
            loadProductsToQueue(masterDbConn);

            // Load Stream Buffer for Transactions and Customers
            List<TransactionRecord> transactionBuffer = loadStreamBuffer(transactionsDbConn);
            Map<Integer, Customer> customerBuffer = loadCustomers(transactionsDbConn);

            // Perform ETL process
            processChunks(starSchemaDbConn, transactionBuffer, customerBuffer);

            System.out.println("ETL process completed successfully and star schema populated!");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Load products into a queue in chunks of 20 (disk buffer simulation)
    private static void loadProductsToQueue(Connection conn) throws SQLException {
        String query = "SELECT * FROM product_dimension";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            List<Product> productChunk = new ArrayList<>();
            int counter = 0;

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getBigDecimal("product_price"),
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getInt("store_id"),
                        rs.getString("store_name")
                );
                productChunk.add(product);
                counter++;

                if (counter % 20 == 0) {
                    productQueue.add(productChunk);
                    productChunk = new ArrayList<>();
                }
            }

            // Add remaining items if any
            if (!productChunk.isEmpty()) {
                productQueue.add(productChunk);
            }
        }
        System.out.println("Products queued in chunks: " + productQueue.size());
    }

    // Load transactions into a stream buffer
    private static List<TransactionRecord> loadStreamBuffer(Connection conn) throws SQLException {
        List<TransactionRecord> transactionBuffer = new ArrayList<>();
        String query = "SELECT * FROM transactions_data";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                TransactionRecord transaction = new TransactionRecord(
                        rs.getInt("order_id"),
                        rs.getDate("order_date"),
                        rs.getInt("product_id"),
                        rs.getInt("customer_id"),
                        rs.getInt("quantity")
                );
                transactionBuffer.add(transaction);
            }
        }
        System.out.println("Transactions loaded into stream buffer: " + transactionBuffer.size());
        return transactionBuffer;
    }

    // Load customers into a map
    private static Map<Integer, Customer> loadCustomers(Connection conn) throws SQLException {
        Map<Integer, Customer> customerMap = new HashMap<>();
        String query = "SELECT * FROM customers_data";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                Customer customer = new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("gender")
                );
                customerMap.put(customer.getCustomerId(), customer);
            }
        }
        System.out.println("Customers loaded: " + customerMap.size());
        return customerMap;
    }

    // Process chunks of data from the queue and stream buffer
    private static void processChunks(Connection starSchemaConn, List<TransactionRecord> transactionBuffer, Map<Integer, Customer> customerBuffer) throws SQLException {
        while (!productQueue.isEmpty()) {
            List<Product> productChunk = productQueue.poll();

            Map<Integer, Product> productMap = new HashMap<>();
            for (Product product : productChunk) {
                productMap.put(product.getProductId(), product);
            }

            for (TransactionRecord transaction : transactionBuffer) {
                Product product = productMap.get(transaction.getProductId());
                Customer customer = customerBuffer.get(transaction.getCustomerId());

                if (product != null && customer != null) {
                    insertCustomerDimension(starSchemaConn, customer);
                    insertProductDimension(starSchemaConn, product);
                    insertDateDimension(starSchemaConn, transaction.getOrderDate());

                    BigDecimal totalSale = product.getProductPrice().multiply(new BigDecimal(transaction.getQuantity()));
                    insertSalesFact(starSchemaConn, transaction.getOrderId(), transaction.getProductId(), transaction.getCustomerId(), transaction.getOrderDate(), transaction.getQuantity(), totalSale);
                }
            }
        }
    }

    // Insert into customer dimension table
    private static void insertCustomerDimension(Connection conn, Customer customer) throws SQLException {
        String query = "INSERT IGNORE INTO customer_dimension (customer_id, customer_name, gender) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, customer.getCustomerId());
            stmt.setString(2, customer.getCustomerName());
            stmt.setString(3, customer.getGender());
            stmt.executeUpdate();
        }
    }

    // Insert into product dimension table
    private static void insertProductDimension(Connection conn, Product product) throws SQLException {
        String query = "INSERT IGNORE INTO product_dimension (product_id, product_name, product_price, supplier_id, supplier_name, store_id, store_name) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, product.getProductId());
            stmt.setString(2, product.getProductName());
            stmt.setBigDecimal(3, product.getProductPrice());
            stmt.setInt(4, product.getSupplierId());
            stmt.setString(5, product.getSupplierName());
            stmt.setInt(6, product.getStoreId());
            stmt.setString(7, product.getStoreName());
            stmt.executeUpdate();
        }
    }

    // Insert into date dimension table
    private static void insertDateDimension(Connection conn, Date date) throws SQLException {
        String query = "INSERT IGNORE INTO date_dimension (date_id, day, month, year, weekday) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, date);
            stmt.setInt(2, date.toLocalDate().getDayOfMonth());
            stmt.setInt(3, date.toLocalDate().getMonthValue());
            stmt.setInt(4, date.toLocalDate().getYear());
            stmt.setString(5, date.toLocalDate().getDayOfWeek().toString());
            stmt.executeUpdate();
        }
    }

    // Insert into sales fact table
    private static void insertSalesFact(Connection conn, int orderId, int productId, int customerId, Date dateId, int quantity, BigDecimal totalSale) throws SQLException {
        String query = "INSERT INTO sales_fact (order_id, product_id, customer_id, date_id, quantity, total_sale) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, orderId);
            stmt.setInt(2, productId);
            stmt.setInt(3, customerId);
            stmt.setDate(4, dateId);
            stmt.setInt(5, quantity);
            stmt.setBigDecimal(6, totalSale);
            stmt.executeUpdate();
        }
    }

    // Supporting Product class (nested within MeshJoinETL)
    static class Product {
        private int productId;
        private String productName;
        private BigDecimal productPrice;
        private int supplierId;
        private String supplierName;
        private int storeId;
        private String storeName;

        public Product(int productId, String productName, BigDecimal productPrice, int supplierId, String supplierName, int storeId, String storeName) {
            this.productId = productId;
            this.productName = productName;
            this.productPrice = productPrice;
            this.supplierId = supplierId;
            this.supplierName = supplierName;
            this.storeId = storeId;
            this.storeName = storeName;
        }

        public int getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public BigDecimal getProductPrice() {
            return productPrice;
        }

        public int getSupplierId() {
            return supplierId;
        }

        public String getSupplierName() {
            return supplierName;
        }

        public int getStoreId() {
            return storeId;
        }


        public String getStoreName() {
            return storeName;
        }
    }

    // Supporting Customer class (nested within MeshJoinETL)
    static class Customer {
        private int customerId;
        private String customerName;
        private String gender;

        public Customer(int customerId, String customerName, String gender) {
            this.customerId = customerId;
            this.customerName = customerName;
            this.gender = gender;
        }

        public int getCustomerId() {
            return customerId;
        }

        public String getCustomerName() {
            return customerName;
        }

        public String getGender() {
            return gender;
        }
    }

    // Supporting TransactionRecord class (nested within MeshJoinETL)
    static class TransactionRecord {
        private int orderId;
        private Date orderDate;
        private int productId;
        private int customerId;
        private int quantity;

        public TransactionRecord(int orderId, Date orderDate, int productId, int customerId, int quantity) {
            this.orderId = orderId;
            this.orderDate = orderDate;
            this.productId = productId;
            this.customerId = customerId;
            this.quantity = quantity;
        }

        public int getOrderId() {
            return orderId;
        }

        public Date getOrderDate() {
            return orderDate;
        }

        public int getProductId() {
            return productId;
        }

        public int getCustomerId() {
            return customerId;
        }

        public int getQuantity() {
            return quantity;
        }
    }
}

