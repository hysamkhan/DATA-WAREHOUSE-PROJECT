
# METRO Shopping Store Data Warehousing Project

This project involves designing and implementing a real-time Data Warehouse for METRO Shopping Store, including data generation, ETL pipeline, and OLAP queries.

## Steps to Run the Project

### 1. Set Up the Database
1. Open your MySQL server.
2. Execute the SQL file to create the schema and load initial data:
   ```bash
   mysql -u root -p < schema_creation.sql
   ```

### 2. Run the Java ETL Pipeline
1. Open the `MeshJoinETL.java` file in your IDE (e.g., IntelliJ IDEA).
2. Update the database credentials in the file.
3. Compile and run the ETL pipeline:
   ```bash
   javac MeshJoinETL.java
   java MeshJoinETL
   ```

### 3. Generate Real-Time Data
1. Open the `RandomTransactionGenerator.java` file in your IDE.
2. Update the database credentials in the file.
3. Compile and run the real-time data generator:
   ```bash
   javac RandomTransactionGenerator.java
   java RandomTransactionGenerator
   ```

### 4. Run OLAP Queries
1. Open your MySQL client or database IDE.
2. Execute the OLAP queries file for analysis:
   ```bash
   mysql -u root -p < olap_queries.sql
   ```

### Notes
- Ensure the MySQL server is running and accessible.
- Update database credentials in Java files before running the project.
- Adjust file paths in the SQL files if required.

