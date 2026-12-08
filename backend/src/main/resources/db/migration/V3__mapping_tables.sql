-- Deleting an item removes its mappings; a mapped customer or supplier cannot be deleted.

CREATE TABLE item_customer_mapping (
  id          INT      NOT NULL AUTO_INCREMENT,
  item_id     INT      NOT NULL,
  customer_id INT      NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uk_item_customer UNIQUE (item_id, customer_id),
  CONSTRAINT fk_icm_item     FOREIGN KEY (item_id)     REFERENCES item_master (id) ON DELETE CASCADE,
  CONSTRAINT fk_icm_customer FOREIGN KEY (customer_id) REFERENCES customer_master (id),
  INDEX ix_icm_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE item_supplier_mapping (
  id          INT      NOT NULL AUTO_INCREMENT,
  item_id     INT      NOT NULL,
  supplier_id INT      NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uk_item_supplier UNIQUE (item_id, supplier_id),
  CONSTRAINT fk_ism_item     FOREIGN KEY (item_id)     REFERENCES item_master (id) ON DELETE CASCADE,
  CONSTRAINT fk_ism_supplier FOREIGN KEY (supplier_id) REFERENCES supplier_master (id),
  INDEX ix_ism_supplier (supplier_id)
) ENGINE=InnoDB;
