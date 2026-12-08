-- Lookup tables behind the FK columns of the three masters.
-- The problem statement names the FK columns but not these tables; structure is deliberately minimal.

CREATE TABLE country (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_country_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE state (
  id         INT          NOT NULL AUTO_INCREMENT,
  country_id INT          NOT NULL,
  name       VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_state_country_name UNIQUE (country_id, name),
  CONSTRAINT fk_state_country FOREIGN KEY (country_id) REFERENCES country (id)
) ENGINE=InnoDB;

CREATE TABLE city (
  id       INT          NOT NULL AUTO_INCREMENT,
  state_id INT          NOT NULL,
  name     VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_city_state_name UNIQUE (state_id, name),
  CONSTRAINT fk_city_state FOREIGN KEY (state_id) REFERENCES state (id)
) ENGINE=InnoDB;

CREATE TABLE branch (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_branch_name UNIQUE (name)
) ENGINE=InnoDB;

-- Audit reference only. No credentials: authentication is out of scope.
CREATE TABLE app_user (
  id       INT          NOT NULL AUTO_INCREMENT,
  username VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_app_user_username UNIQUE (username)
) ENGINE=InnoDB;

CREATE TABLE category (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_category_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE sub_category (
  id          INT          NOT NULL AUTO_INCREMENT,
  category_id INT          NOT NULL,
  name        VARCHAR(150) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_sub_category_name UNIQUE (category_id, name),
  CONSTRAINT fk_sub_category_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE=InnoDB;

CREATE TABLE manufacturer (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(200) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_manufacturer_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE colour (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_colour_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE unit (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(50)  NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_unit_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE customer_type (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_customer_type_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE supplier_type (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_supplier_type_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE consignee (
  id   INT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(255) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_consignee_name UNIQUE (name)
) ENGINE=InnoDB;
