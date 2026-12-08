-- Removes the optional demo data. Fails without changes if a demo record is mapped to one of your own items.
START TRANSACTION;
DELETE FROM item_master WHERE item_code LIKE 'DEMO-%';
DELETE FROM customer_master WHERE cust_code LIKE 'DEMO-%';
DELETE FROM supplier_master WHERE supp_code LIKE 'DEMO-%';
-- Demo lookups are removed only when nothing else refers to them. Values are matched by name, so an unused
-- value with the same name that was typed by hand is removed too.
DELETE FROM sub_category WHERE name IN ('Bolts', 'Nuts', 'Washers')
  AND category_id IN (SELECT id FROM category WHERE name = 'Demo Fasteners')
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.sub_category_id = sub_category.id);
DELETE FROM city WHERE (state_id, name) IN (
    SELECT s.id, d.city
    FROM (VALUES ROW('Maharashtra', 'Pune'), ROW('Maharashtra', 'Mumbai'), ROW('Maharashtra', 'Nashik'),
                 ROW('Gujarat', 'Ahmedabad'), ROW('Gujarat', 'Rajkot')) AS d (state, city)
    JOIN state s ON s.name = d.state
    JOIN country co ON co.id = s.country_id AND co.name = 'India')
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.city_id = city.id)
  AND NOT EXISTS (SELECT 1 FROM supplier_master x WHERE x.city_id = city.id);
DELETE FROM consignee WHERE name = 'Demo Consignee'
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.consignee_id = consignee.id);
DELETE FROM category WHERE name = 'Demo Fasteners'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.category_id = category.id)
  AND NOT EXISTS (SELECT 1 FROM sub_category x WHERE x.category_id = category.id);
DELETE FROM manufacturer WHERE name = 'Demo Manufacturer'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.manufacturer_id = manufacturer.id);
DELETE FROM colour WHERE name IN ('Demo Silver', 'Black', 'White', 'Silver', 'Grey')
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.colour_id = colour.id);
DELETE FROM customer_type WHERE name IN ('Demo Dealer', 'Distributor', 'Retailer', 'Manufacturer', 'Direct Customer')
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.customer_type_id = customer_type.id);
DELETE FROM supplier_type WHERE name IN ('Demo Vendor', 'Manufacturer', 'Raw Material Supplier', 'Distributor')
  AND NOT EXISTS (SELECT 1 FROM supplier_master x WHERE x.supp_type_id = supplier_type.id);
DELETE FROM branch WHERE name = 'Demo Branch'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.branch_id = branch.id)
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.branch_id = branch.id)
  AND NOT EXISTS (SELECT 1 FROM supplier_master x WHERE x.branch_id = branch.id);
COMMIT;
