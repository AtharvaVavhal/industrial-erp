-- OPTIONAL demo data for local testing. Not a migration and never loaded automatically.
-- Demo masters carry a DEMO- code. Dropdown values are illustrative, not official company master data.
-- Safe to run more than once: existing values are left as they are.
START TRANSACTION;

INSERT INTO category (name) VALUES ('Demo Fasteners') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO manufacturer (name) VALUES ('Demo Manufacturer') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO colour (name) VALUES ('Demo Silver') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO customer_type (name) VALUES ('Demo Dealer') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO supplier_type (name) VALUES ('Demo Vendor') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO branch (name) VALUES ('Demo Branch') ON DUPLICATE KEY UPDATE id = id;

-- Illustrative dropdown values.
INSERT INTO sub_category (category_id, name)
SELECT c.id, d.name FROM (VALUES ROW('Bolts'), ROW('Nuts'), ROW('Washers')) AS d (name)
JOIN category c ON c.name = 'Demo Fasteners'
ON DUPLICATE KEY UPDATE sub_category.id = sub_category.id;

INSERT INTO city (state_id, name)
SELECT s.id, d.city
FROM (VALUES ROW('Maharashtra', 'Pune'), ROW('Maharashtra', 'Mumbai'), ROW('Maharashtra', 'Nashik'),
             ROW('Gujarat', 'Ahmedabad'), ROW('Gujarat', 'Rajkot')) AS d (state, city)
JOIN country co ON co.name = 'India'
JOIN state s ON s.country_id = co.id AND s.name = d.state
ON DUPLICATE KEY UPDATE city.id = city.id;

INSERT INTO customer_type (name) VALUES ('Distributor'), ('Retailer'), ('Manufacturer'), ('Direct Customer')
ON DUPLICATE KEY UPDATE id = id;
INSERT INTO supplier_type (name) VALUES ('Manufacturer'), ('Raw Material Supplier'), ('Distributor')
ON DUPLICATE KEY UPDATE id = id;
INSERT INTO consignee (name) VALUES ('Demo Consignee') ON DUPLICATE KEY UPDATE id = id;
INSERT INTO colour (name) VALUES ('Black'), ('White'), ('Silver'), ('Grey') ON DUPLICATE KEY UPDATE id = id;

INSERT INTO item_master (item_code, item_name, material, hsn_code, gst_rate, purchase_cost, selling_price,
                         category_id, manufacturer_id, colour_id, color, unit_id, uom)
SELECT d.code, d.name, d.material, '7318', 18.00, d.cost, d.price, c.id, m.id, col.id, col.name, u.id, u.name
FROM (VALUES ROW('DEMO-ITEM-001', 'Demo Hex Bolt M8', 'Mild Steel', 4.50, 6.00),
             ROW('DEMO-ITEM-002', 'Demo Hex Nut M8', 'Mild Steel', 1.20, 2.00),
             ROW('DEMO-ITEM-003', 'Demo Flat Washer M8', 'Stainless Steel', 0.60, 1.00))
     AS d (code, name, material, cost, price)
JOIN category c ON c.name = 'Demo Fasteners'
JOIN manufacturer m ON m.name = 'Demo Manufacturer'
JOIN colour col ON col.name = 'Demo Silver'
JOIN unit u ON u.name = 'Nos'
ON DUPLICATE KEY UPDATE item_master.id = item_master.id;

INSERT INTO customer_master (cust_code, cust_name, customer_type_id, state_id, state, country_id, country)
SELECT d.code, d.name, t.id, s.id, s.name, co.id, co.name
FROM (VALUES ROW('DEMO-CUST-001', 'Demo Customer One'), ROW('DEMO-CUST-002', 'Demo Customer Two'))
     AS d (code, name)
JOIN customer_type t ON t.name = 'Demo Dealer'
JOIN state s ON s.name = 'Maharashtra'
JOIN country co ON co.id = s.country_id
ON DUPLICATE KEY UPDATE customer_master.id = customer_master.id;

INSERT INTO supplier_master (supp_code, supp_name, supp_type_id, state_id, state, country_id, country)
SELECT d.code, d.name, t.id, s.id, s.name, co.id, co.name
FROM (VALUES ROW('DEMO-SUPP-001', 'Demo Supplier One'), ROW('DEMO-SUPP-002', 'Demo Supplier Two'))
     AS d (code, name)
JOIN supplier_type t ON t.name = 'Demo Vendor'
JOIN state s ON s.name = 'Gujarat'
JOIN country co ON co.id = s.country_id
ON DUPLICATE KEY UPDATE supplier_master.id = supplier_master.id;

INSERT INTO item_customer_mapping (item_id, customer_id)
SELECT i.id, c.id FROM item_master i JOIN customer_master c
  ON (i.item_code, c.cust_code) IN (('DEMO-ITEM-001', 'DEMO-CUST-001'), ('DEMO-ITEM-001', 'DEMO-CUST-002'),
                                    ('DEMO-ITEM-002', 'DEMO-CUST-001'))
ON DUPLICATE KEY UPDATE item_customer_mapping.id = item_customer_mapping.id;

INSERT INTO item_supplier_mapping (item_id, supplier_id)
SELECT i.id, s.id FROM item_master i JOIN supplier_master s
  ON (i.item_code, s.supp_code) IN (('DEMO-ITEM-001', 'DEMO-SUPP-001'), ('DEMO-ITEM-002', 'DEMO-SUPP-002'),
                                    ('DEMO-ITEM-003', 'DEMO-SUPP-001'))
ON DUPLICATE KEY UPDATE item_supplier_mapping.id = item_supplier_mapping.id;

COMMIT;
