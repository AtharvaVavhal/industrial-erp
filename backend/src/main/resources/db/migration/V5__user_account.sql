-- Login accounts. Deliberately separate from app_user, which only fills the "User" dropdown on the masters.
-- No rows here: accounts are created at startup from the environment.

CREATE TABLE user_account (
  id            INT          NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(10)  NOT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uk_user_account_username UNIQUE (username),
  CONSTRAINT ck_user_account_role CHECK (role IN ('ADMIN', 'VIEWER'))
) ENGINE=InnoDB;
