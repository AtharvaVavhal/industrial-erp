-- Removes the optional demo data. Fails without changes if a demo record is mapped to one of your own items.
START TRANSACTION;
DELETE FROM item_master WHERE item_code LIKE 'DEMO-%';
DELETE FROM customer_master WHERE cust_code LIKE 'DEMO-%';
DELETE FROM supplier_master WHERE supp_code LIKE 'DEMO-%';
-- Demo lookups are removed only when nothing else refers to them.
DELETE FROM category WHERE name = 'Demo Fasteners'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.category_id = category.id)
  AND NOT EXISTS (SELECT 1 FROM sub_category x WHERE x.category_id = category.id);
DELETE FROM manufacturer WHERE name = 'Demo Manufacturer'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.manufacturer_id = manufacturer.id);
DELETE FROM colour WHERE name = 'Demo Silver'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.colour_id = colour.id);
DELETE FROM customer_type WHERE name = 'Demo Dealer'
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.customer_type_id = customer_type.id);
DELETE FROM supplier_type WHERE name = 'Demo Vendor'
  AND NOT EXISTS (SELECT 1 FROM supplier_master x WHERE x.supp_type_id = supplier_type.id);
DELETE FROM branch WHERE name = 'Demo Branch'
  AND NOT EXISTS (SELECT 1 FROM item_master x WHERE x.branch_id = branch.id)
  AND NOT EXISTS (SELECT 1 FROM customer_master x WHERE x.branch_id = branch.id)
  AND NOT EXISTS (SELECT 1 FROM supplier_master x WHERE x.branch_id = branch.id);
COMMIT;
