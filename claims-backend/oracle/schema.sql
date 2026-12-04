-- Oracle 12c+ (identity columns). Run as the application schema owner (e.g. user CLAIMS).
-- Tables: userdetails (login), policydetails, claimdetails. EVERY column is NOT NULL.

CREATE TABLE userdetails (
  user_id        NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  username       VARCHAR2(50)  NOT NULL,
  password_hash  VARCHAR2(100) NOT NULL,            -- BCrypt hash (60 chars), never the plain password
  full_name      VARCHAR2(100) NOT NULL,
  email          VARCHAR2(100) NOT NULL,
  created_on     DATE DEFAULT SYSDATE NOT NULL,
  CONSTRAINT uq_userdetails_username UNIQUE (username)
);

CREATE TABLE policydetails (
  policy_number       VARCHAR2(20)  NOT NULL,
  user_id             NUMBER        NOT NULL,
  policy_status       VARCHAR2(10)  NOT NULL,       -- ACTIVE | EXPIRED
  issue_date          DATE          NOT NULL,
  expiry_date         DATE          NOT NULL,
  policy_holder_name  VARCHAR2(100) NOT NULL,
  lob_name            VARCHAR2(50)  NOT NULL,
  product_name        VARCHAR2(100) NOT NULL,
  CONSTRAINT pk_policydetails  PRIMARY KEY (policy_number),
  CONSTRAINT fk_policy_user    FOREIGN KEY (user_id) REFERENCES userdetails (user_id),
  CONSTRAINT chk_policy_status CHECK (policy_status IN ('ACTIVE', 'EXPIRED')),
  CONSTRAINT chk_policy_dates  CHECK (expiry_date > issue_date)
);
CREATE INDEX ix_policy_user ON policydetails (user_id);

CREATE TABLE claimdetails (
  claim_id            VARCHAR2(12)  NOT NULL,       -- 'C' + 11 digits = 12 characters
  policy_number       VARCHAR2(20)  NOT NULL,
  loss_date           DATE          NOT NULL,
  loss_time           VARCHAR2(5)   NOT NULL,       -- HH24:MI
  nature_of_loss      VARCHAR2(20)  NOT NULL,       -- FIRE | ACCIDENT | LEAKAGE | SHORTAGE
  loss_location       VARCHAR2(200) NOT NULL,
  remarks             VARCHAR2(1000) NOT NULL,
  contact_number      VARCHAR2(15)  NOT NULL,
  approx_loss_amount  NUMBER(14,2)  NOT NULL,
  created_on          TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claimdetails   PRIMARY KEY (claim_id),
  CONSTRAINT fk_claim_policy   FOREIGN KEY (policy_number) REFERENCES policydetails (policy_number),
  CONSTRAINT chk_claim_id      CHECK (REGEXP_LIKE(claim_id, '^C[0-9]{11}$')),
  CONSTRAINT chk_claim_nature  CHECK (nature_of_loss IN ('FIRE', 'ACCIDENT', 'LEAKAGE', 'SHORTAGE')),
  CONSTRAINT chk_claim_time    CHECK (REGEXP_LIKE(loss_time, '^([01][0-9]|2[0-3]):[0-5][0-9]$')),
  CONSTRAINT chk_claim_phone   CHECK (REGEXP_LIKE(contact_number, '^[0-9]{10}$')),
  CONSTRAINT chk_claim_amount  CHECK (approx_loss_amount > 0)
);
CREATE INDEX ix_claim_policy ON claimdetails (policy_number);
CREATE INDEX ix_claim_lossdt ON claimdetails (loss_date);

-- Optional: create the application user first (run as a DBA, e.g. in the XEPDB1 pluggable database)
-- CREATE USER claims IDENTIFIED BY claims QUOTA UNLIMITED ON USERS;
-- GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE TO claims;
