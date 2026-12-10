-- Optimistic locking: an update must name the version it was based on, so it cannot overwrite a newer save.

ALTER TABLE item_master     ADD COLUMN version INT NOT NULL DEFAULT 0;
ALTER TABLE customer_master ADD COLUMN version INT NOT NULL DEFAULT 0;
ALTER TABLE supplier_master ADD COLUMN version INT NOT NULL DEFAULT 0;
