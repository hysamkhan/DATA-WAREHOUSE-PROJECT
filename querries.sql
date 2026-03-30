-- Q1. Top Revenue-Generating Products on Weekdays and Weekends with Monthly Drill-Down
SELECT 
    p.product_name,
    d.month,
    CASE 
        WHEN d.weekday IN ('SATURDAY', 'SUNDAY') THEN 'Weekend'
        ELSE 'Weekday'
    END AS day_type,
    SUM(sf.total_sale) AS total_revenue
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
JOIN 
    date_dimension d ON sf.date_id = d.date_id
WHERE 
    d.year = 2019 
GROUP BY 
    p.product_name, d.month, day_type
ORDER BY 
    day_type, d.month, total_revenue DESC
LIMIT 5;

-- Q2. Trend Analysis of Store Revenue Growth Rate Quarterly for 2017
WITH quarterly_revenue AS (
    SELECT 
        p.store_id,
        p.store_name,
        QUARTER(d.date_id) AS quarter,
        SUM(sf.total_sale) AS total_revenue
    FROM 
        sales_fact sf
    JOIN 
        product_dimension p ON sf.product_id = p.product_id
    JOIN 
        date_dimension d ON sf.date_id = d.date_id
    WHERE 
        d.year = 2017
    GROUP BY 
        p.store_id, p.store_name, QUARTER(d.date_id)
)
SELECT 
    store_name,
    quarter,
    total_revenue,
    ROUND(
        (total_revenue - LAG(total_revenue) OVER (PARTITION BY store_name ORDER BY quarter)) /
        LAG(total_revenue) OVER (PARTITION BY store_name ORDER BY quarter) * 100, 2
    ) AS growth_rate
FROM 
    quarterly_revenue
ORDER BY 
    store_name, quarter;
-- Q3. Detailed Supplier Sales Contribution by Store and Product Category
SELECT 
    p.store_name,
    p.supplier_name,
    p.product_name,
    SUM(sf.total_sale) AS total_sales
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
GROUP BY 
    p.store_name, p.supplier_name, p.product_name
ORDER BY 
    p.store_name, p.supplier_name, total_sales DESC;

-- Q4. Seasonal Analysis of Product Sales by Region Using Dynamic Drill-Down
SELECT 
    CASE 
        WHEN MONTH(d.date_id) IN (3, 4, 5) THEN 'Spring'
        WHEN MONTH(d.date_id) IN (6, 7, 8) THEN 'Summer'
        WHEN MONTH(d.date_id) IN (9, 10, 11) THEN 'Fall'
        ELSE 'Winter'
    END AS season,
    p.store_name,
    p.product_name,
    SUM(sf.total_sale) AS total_sales
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
JOIN 
    date_dimension d ON sf.date_id = d.date_id
GROUP BY 
    season, p.store_name, p.product_name
ORDER BY 
    season, total_sales DESC;

-- Q5. Store-Wise and Supplier-Wise Monthly Revenue Volatility
WITH monthly_revenue AS (
    SELECT 
        p.store_id,
        p.store_name,
        p.supplier_id,
        p.supplier_name,
        d.year,
        d.month,
        SUM(sf.total_sale) AS monthly_revenue
    FROM 
        sales_fact sf
    JOIN 
        product_dimension p ON sf.product_id = p.product_id
    JOIN 
        date_dimension d ON sf.date_id = d.date_id
    GROUP BY 
        p.store_id, p.store_name, p.supplier_id, p.supplier_name, d.year, d.month
)
SELECT 
    store_name,
    supplier_name,
    CONCAT(year, '-', LPAD(month, 2, '0')) AS month,
    monthly_revenue,
    ROUND(
        (monthly_revenue - LAG(monthly_revenue) OVER (PARTITION BY store_id, supplier_id ORDER BY year, month)) /
        LAG(monthly_revenue) OVER (PARTITION BY store_id, supplier_id ORDER BY year, month) * 100, 2
    ) AS revenue_volatility
FROM 
    monthly_revenue
ORDER BY 
    store_name, supplier_name, year, month;
-- Q6. Top 5 Products Purchased Together Across Multiple Orders (Product Affinity Analysis)
WITH product_pairs AS (
    SELECT 
        sf1.order_id,
        sf1.product_id AS product_1,
        sf2.product_id AS product_2
    FROM 
        sales_fact sf1
    JOIN 
        sales_fact sf2 
        ON sf1.order_id = sf2.order_id AND sf1.product_id < sf2.product_id
)
SELECT 
    p1.product_name AS product_1_name,
    p2.product_name AS product_2_name,
    COUNT(*) AS purchase_count
FROM 
    product_pairs pp
JOIN 
    product_dimension p1 ON pp.product_1 = p1.product_id
JOIN 
    product_dimension p2 ON pp.product_2 = p2.product_id
GROUP BY 
    product_1_name, product_2_name
ORDER BY 
    purchase_count DESC
LIMIT 5;
-- Q7. Yearly Revenue Trends by Store, Supplier, and Product with ROLLUP
SELECT 
    p.store_name,
    p.supplier_name,
    p.product_name,
    SUM(sf.total_sale) AS yearly_revenue
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
JOIN 
    date_dimension d ON sf.date_id = d.date_id
WHERE 
    d.year = 2023 -- Replace with desired year
GROUP BY 
    ROLLUP(p.store_name, p.supplier_name, p.product_name)
ORDER BY 
    p.store_name, p.supplier_name, p.product_name;
-- Q8. Revenue and Volume-Based Sales Analysis for Each Product for H1 and H2
SELECT 
    p.product_name,
    CASE 
        WHEN MONTH(d.date_id) BETWEEN 1 AND 6 THEN 'H1'
        ELSE 'H2'
    END AS half,
    SUM(sf.total_sale) AS total_revenue,
    SUM(sf.quantity) AS total_quantity
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
JOIN 
    date_dimension d ON sf.date_id = d.date_id
GROUP BY 
    p.product_name, half
ORDER BY 
    p.product_name, half;

-- Q9. Identify High Revenue Spikes in Product Sales and Highlight Outliers
WITH daily_sales AS (
    SELECT 
        sf.product_id,
        p.product_name,
        d.date_id,
        SUM(sf.total_sale) AS daily_total,
        AVG(SUM(sf.total_sale)) OVER (PARTITION BY sf.product_id) AS daily_avg
    FROM 
        sales_fact sf
    JOIN 
        product_dimension p ON sf.product_id = p.product_id
    JOIN 
        date_dimension d ON sf.date_id = d.date_id
    GROUP BY 
        sf.product_id, p.product_name, d.date_id
)
SELECT 
    product_id,
    product_name,
    date_id,
    daily_total,
    daily_avg,
    CASE 
        WHEN daily_total > 2 * daily_avg THEN 'Spike'
        ELSE 'Normal'
    END AS status
FROM 
    daily_sales;

-- Q10. Create a View for Region-Store Quarterly Sales
CREATE VIEW REGION_STORE_QUARTERLY_SALES AS
SELECT 
    p.store_name,
    p.supplier_name,
    QUARTER(d.date_id) AS quarter,
    SUM(sf.total_sale) AS quarterly_sales
FROM 
    sales_fact sf
JOIN 
    product_dimension p ON sf.product_id = p.product_id
JOIN 
    date_dimension d ON sf.date_id = d.date_id
GROUP BY 
    p.store_name, p.supplier_name, QUARTER(d.date_id)
ORDER BY 
    p.store_name, p.supplier_name, quarter;
    
    
    SELECT * FROM REGION_STORE_QUARTERLY_SALES;