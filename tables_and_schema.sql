-- Create the MASTER_DATABASE

CREATE DATABASE IF NOT EXISTS MASTER_DATABASE;
USE MASTER_DATABASE;

-- Drop table if it exists (to avoid conflicts)
DROP TABLE IF EXISTS product_dimension;

-- Create product dimension table
CREATE TABLE product_dimension (
    product_id INT PRIMARY KEY,          -- Unique product ID
    product_name VARCHAR(255) NOT NULL, -- Product name
    product_price DECIMAL(10, 2) NOT NULL, -- Price per product
    supplier_id INT,                    -- Supplier's ID
    supplier_name VARCHAR(255),         -- Supplier's name
    store_id INT,                       -- Store ID
    store_name VARCHAR(255)             -- Store name
);



SELECT * FROM product_dimension;





-- Create the Transactions_Database
CREATE DATABASE IF NOT EXISTS Transactions_Database;
USE Transactions_Database;

-- Drop tables if they exist (to avoid conflicts)
DROP TABLE IF EXISTS transactions_data;
DROP TABLE IF EXISTS customers_data;

-- Create transactions data table
CREATE TABLE transactions_data (
    order_id INT PRIMARY KEY,           -- Unique order ID
    order_date DATE,                    -- Order date
    product_id INT,                     -- Foreign key to product_dimension
    customer_id INT,                    -- Foreign key to customer_dimension
    quantity INT NOT NULL               -- Quantity purchased
);

-- Create customers data table
CREATE TABLE customers_data (
    customer_id INT PRIMARY KEY,        -- Unique customer ID
    customer_name VARCHAR(255) NOT NULL, -- Customer's full name
    gender VARCHAR(10)                  -- Gender (Male/Female)
);

-- Load data from transactions_data.csv into transactions_data
LOAD DATA INFILE '/Users/hysamkhan/Desktop/transactions_data.csv'
INTO TABLE transactions_data
FIELDS TERMINATED BY ',' 
ENCLOSED BY '"'
LINES TERMINATED BY '\n'
IGNORE 1 ROWS
(order_id, order_date, product_id, customer_id, quantity);

-- Load data from customers_data.csv into customers_data
LOAD DATA INFILE '/Users/hysamkhan/Desktop/customers_data.csv'
INTO TABLE customers_data
FIELDS TERMINATED BY ',' 
ENCLOSED BY '"'
LINES TERMINATED BY '\n'
IGNORE 1 ROWS
(customer_id, customer_name, gender);


USE Transactions_Database;
SELECT * FROM transactions_data;
SELECT * FROM customers_data;


-- STAR SCHEMA




-- Create the hysam_metro database (DW)
CREATE DATABASE IF NOT EXISTS hysam_metro;
USE hysam_metro;

-- Drop existing tables to avoid conflicts
DROP TABLE IF EXISTS sales_fact;
DROP TABLE IF EXISTS customer_dimension;
DROP TABLE IF EXISTS product_dimension;
DROP TABLE IF EXISTS date_dimension;

-- Create customer dimension table
CREATE TABLE customer_dimension (
    customer_id INT PRIMARY KEY,          -- Unique customer ID
    customer_name VARCHAR(255) NOT NULL, -- Customer's full name
    gender VARCHAR(10)                   -- Gender (Male/Female)
);

-- Create product dimension table
CREATE TABLE product_dimension (
    product_id INT PRIMARY KEY,          -- Unique product ID
    product_name VARCHAR(255) NOT NULL, -- Product name
    product_price DECIMAL(10, 2) NOT NULL, -- Price per product
    supplier_id INT,                    -- Supplier's ID
    supplier_name VARCHAR(255),         -- Supplier's name
    store_id INT,                       -- Store ID
    store_name VARCHAR(255)             -- Store name
);

-- Create date dimension table
CREATE TABLE date_dimension (
    date_id DATE PRIMARY KEY,           -- Unique date identifier
    day INT NOT NULL,                   -- Day of the month
    month INT NOT NULL,                 -- Month number
    year INT NOT NULL,                  -- Year
    weekday VARCHAR(10) NOT NULL        -- Weekday (e.g., Monday, Tuesday)
);

-- Create fact table
CREATE TABLE sales_fact (
    transaction_id INT PRIMARY KEY AUTO_INCREMENT, -- Unique transaction ID
    order_id INT,                    -- Order ID from source
    product_id INT,                  -- Foreign key to product_dimension
    customer_id INT,                 -- Foreign key to customer_dimension
    date_id DATE,                    -- Foreign key to date_dimension
    quantity INT NOT NULL,           -- Quantity sold
    total_sale DECIMAL(10, 2),       -- Total sale (calculated as quantity * product_price)
    FOREIGN KEY (product_id) REFERENCES product_dimension(product_id),
    FOREIGN KEY (customer_id) REFERENCES customer_dimension(customer_id),
    FOREIGN KEY (date_id) REFERENCES date_dimension(date_id)
);


SELECT COUNT(*) FROM product_dimension;
SELECT COUNT(*) FROM transactions_data;
SELECT COUNT(*) FROM customers_data;
use hysam_metro;

SELECT * FROM product_dimension;
SELECT * FROM date_dimension;
SELECT * FROM sales_fact;

SELECT COUNT(*) AS total_rows
FROM transactions_data;