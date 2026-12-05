CREATE TABLE userdetails (
    user_id NUMBER PRIMARY KEY,
    username VARCHAR2(50) NOT NULL UNIQUE,
    password_hash VARCHAR2(100) NOT NULL,
    full_name VARCHAR2(100) NOT NULL,
    email VARCHAR2(100) NOT NULL,
    created_on DATE DEFAULT SYSDATE NOT NULL
);


CREATE SEQUENCE userdetails_seq
START WITH 1
INCREMENT BY 1;

CREATE OR REPLACE TRIGGER trg_userdetails_id
BEFORE INSERT ON userdetails
FOR EACH ROW
BEGIN
    IF :NEW.user_id IS NULL THEN
        SELECT userdetails_seq.NEXTVAL
        INTO :NEW.user_id
        FROM dual;
    END IF;
END;
/




CREATE TABLE policydetails (
    policy_number VARCHAR2(20) PRIMARY KEY,
    user_id NUMBER NOT NULL,
    policy_status VARCHAR2(10) NOT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    policy_holder_name VARCHAR2(100) NOT NULL,
    lob_name VARCHAR2(50) NOT NULL,
    product_name VARCHAR2(100) NOT NULL,

    CONSTRAINT fk_policy_user
    FOREIGN KEY (user_id)
    REFERENCES userdetails(user_id),

    CONSTRAINT chk_policy_status
    CHECK (policy_status IN ('ACTIVE', 'EXPIRED')),

    CONSTRAINT chk_policy_dates
    CHECK (expiry_date > issue_date)
);

CREATE INDEX ix_policy_user
ON policydetails(user_id);


CREATE TABLE claimdetails (
    claim_id VARCHAR2(12) PRIMARY KEY,
    policy_number VARCHAR2(20) NOT NULL,
    loss_date DATE NOT NULL,
    loss_time VARCHAR2(5) NOT NULL,
    nature_of_loss VARCHAR2(20) NOT NULL,
    loss_location VARCHAR2(200) NOT NULL,
    remarks VARCHAR2(1000) NOT NULL,
    contact_number VARCHAR2(15) NOT NULL,
    approx_loss_amount NUMBER(14,2) NOT NULL,
    created_on TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,

    CONSTRAINT fk_claim_policy
    FOREIGN KEY (policy_number)
    REFERENCES policydetails(policy_number),

    CONSTRAINT chk_claim_id
    CHECK (REGEXP_LIKE(claim_id, '^C[0-9]{11}$')),

    CONSTRAINT chk_claim_nature
    CHECK (nature_of_loss IN ('FIRE', 'ACCIDENT', 'LEAKAGE', 'SHORTAGE')),

    CONSTRAINT chk_claim_time
    CHECK (REGEXP_LIKE(loss_time, '^([01][0-9]|2[0-3]):[0-5][0-9]$')),

    CONSTRAINT chk_claim_phone
    CHECK (REGEXP_LIKE(contact_number, '^[0-9]{10}$')),

    CONSTRAINT chk_claim_amount
    CHECK (approx_loss_amount > 0)
);

CREATE INDEX ix_claim_policy
ON claimdetails(policy_number);

CREATE INDEX ix_claim_lossdt
ON claimdetails(loss_date);




SELECT TABLE_NAME
FROM USER_TABLES
WHERE TABLE_NAME IN (
    'USERDETAILS',
    'POLICYDETAILS',
    'CLAIMDETAILS'
);

-- ---------- 1. Roles: CLAIMANT (customer) | OFFICER (claims staff) | MANAGER ----------
ALTER TABLE userdetails ADD (role VARCHAR2(10) DEFAULT 'CLAIMANT' NOT NULL);
ALTER TABLE userdetails ADD CONSTRAINT chk_user_role CHECK (role IN ('CLAIMANT', 'OFFICER', 'MANAGER'));

-- ---------- 2. Claim lifecycle status on the existing table ----------
-- SUBMITTED -> UNDER_REVIEW <-> INFO_REQUESTED ; UNDER_REVIEW -> ASSESSED -> APPROVED -> SETTLED
--                                                                       \-> REJECTED
ALTER TABLE claimdetails ADD (
  status      VARCHAR2(20) DEFAULT 'SUBMITTED'    NOT NULL,
  updated_on  TIMESTAMP    DEFAULT SYSTIMESTAMP   NOT NULL
);
ALTER TABLE claimdetails ADD CONSTRAINT chk_claim_status CHECK (status IN
  ('SUBMITTED', 'UNDER_REVIEW', 'INFO_REQUESTED', 'ASSESSED', 'APPROVED', 'REJECTED', 'SETTLED'));
CREATE INDEX ix_claim_status ON claimdetails (status);

UPDATE claimdetails SET updated_on = created_on;   -- existing claims: last update = registration time

-- ---------- 3. Who is handling the claim (a row exists only once someone picks it up) ----------
CREATE TABLE claimassignment (
  claim_id     VARCHAR2(12) NOT NULL,
  officer_id   NUMBER       NOT NULL,
  assigned_on  TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claimassignment PRIMARY KEY (claim_id),          -- PK = one officer per claim, blocks double pick-up
  CONSTRAINT fk_assign_claim    FOREIGN KEY (claim_id)   REFERENCES claimdetails (claim_id),
  CONSTRAINT fk_assign_officer  FOREIGN KEY (officer_id) REFERENCES userdetails (user_id)
);
CREATE INDEX ix_assign_officer ON claimassignment (officer_id);

-- ---------- 4. Assessment (officer's evaluated loss amount) ----------
CREATE TABLE claimassessment (
  claim_id          VARCHAR2(12)   NOT NULL,
  assessed_by       NUMBER         NOT NULL,
  assessed_amount   NUMBER(14,2)   NOT NULL,
  assessment_notes  VARCHAR2(1000) NOT NULL,
  assessed_on       TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claimassessment PRIMARY KEY (claim_id),
  CONSTRAINT fk_assess_claim    FOREIGN KEY (claim_id)    REFERENCES claimdetails (claim_id),
  CONSTRAINT fk_assess_user     FOREIGN KEY (assessed_by) REFERENCES userdetails (user_id),
  CONSTRAINT chk_assess_amount  CHECK (assessed_amount >= 0)
);

-- ---------- 5. Decision (approve / reject) ----------
CREATE TABLE claimdecision (
  claim_id         VARCHAR2(12)   NOT NULL,
  decision         VARCHAR2(10)   NOT NULL,                     -- APPROVED | REJECTED
  approved_amount  NUMBER(14,2)   NOT NULL,                     -- 0 when REJECTED
  decision_reason  VARCHAR2(1000) NOT NULL,
  decided_by       NUMBER         NOT NULL,
  decided_on       TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claimdecision  PRIMARY KEY (claim_id),
  CONSTRAINT fk_decision_claim FOREIGN KEY (claim_id)   REFERENCES claimdetails (claim_id),
  CONSTRAINT fk_decision_user  FOREIGN KEY (decided_by) REFERENCES userdetails (user_id),
  CONSTRAINT chk_decision_val  CHECK (decision IN ('APPROVED', 'REJECTED')),
  CONSTRAINT chk_decision_amt  CHECK (approved_amount >= 0 AND (decision = 'APPROVED' OR approved_amount = 0))
);

-- ---------- 6. Settlement (payment made against an approved claim) ----------
CREATE TABLE claimsettlement (
  claim_id           VARCHAR2(12) NOT NULL,
  settled_amount     NUMBER(14,2) NOT NULL,
  payment_reference  VARCHAR2(50) NOT NULL,
  settled_by         NUMBER       NOT NULL,
  settled_on         TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claimsettlement PRIMARY KEY (claim_id),
  CONSTRAINT fk_settle_claim    FOREIGN KEY (claim_id)   REFERENCES claimdetails (claim_id),
  CONSTRAINT fk_settle_user     FOREIGN KEY (settled_by) REFERENCES userdetails (user_id),
  CONSTRAINT chk_settle_amount  CHECK (settled_amount > 0)
);

-- ---------- 7. "Provide additional information" loop: officer asks, claimant answers ----------
CREATE TABLE claiminforequest (
    request_id    NUMBER PRIMARY KEY,
    claim_id      VARCHAR2(12) NOT NULL,
    requested_by  NUMBER NOT NULL,
    request_text  VARCHAR2(1000) NOT NULL,
    requested_on  TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,

    CONSTRAINT fk_inforeq_claim
        FOREIGN KEY (claim_id) REFERENCES claimdetails(claim_id),

    CONSTRAINT fk_inforeq_user
        FOREIGN KEY (requested_by) REFERENCES userdetails(user_id)
);
CREATE SEQUENCE seq_claiminforequest
START WITH 1
INCREMENT BY 1;

CREATE OR REPLACE TRIGGER trg_claiminforequest
BEFORE INSERT ON claiminforequest
FOR EACH ROW
BEGIN
    IF :NEW.request_id IS NULL THEN
        SELECT seq_claiminforequest.NEXTVAL
        INTO :NEW.request_id
        FROM dual;
    END IF;
END;
/



CREATE INDEX ix_inforeq_claim ON claiminforequest (claim_id);

CREATE TABLE claiminforesponse (                                -- no row = request still open
  request_id     NUMBER         NOT NULL,
  responded_by   NUMBER         NOT NULL,
  response_text  VARCHAR2(1000) NOT NULL,
  responded_on   TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_claiminforesponse PRIMARY KEY (request_id),
  CONSTRAINT fk_inforesp_req  FOREIGN KEY (request_id)   REFERENCES claiminforequest (request_id),
  CONSTRAINT fk_inforesp_user FOREIGN KEY (responded_by) REFERENCES userdetails (user_id)
);

-- ---------- 8. Audit trail = the claim timeline shown to claimant and staff ----------
CREATE TABLE claimhistory (
    history_id   NUMBER NOT NULL,
    claim_id     VARCHAR2(12) NOT NULL,
    from_status  VARCHAR2(20) NOT NULL,
    to_status    VARCHAR2(20) NOT NULL,
    changed_by   NUMBER NOT NULL,
    note         VARCHAR2(1000) NOT NULL,
    changed_on   TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,

    CONSTRAINT pk_claimhistory PRIMARY KEY (history_id),

    CONSTRAINT fk_hist_claim
        FOREIGN KEY (claim_id)
        REFERENCES claimdetails (claim_id),

    CONSTRAINT fk_hist_user
        FOREIGN KEY (changed_by)
        REFERENCES userdetails (user_id)
);
CREATE SEQUENCE seq_claimhistory
START WITH 1
INCREMENT BY 1;
CREATE INDEX ix_hist_claim ON claimhistory (claim_id, changed_on);
CREATE OR REPLACE TRIGGER trg_claimhistory
BEFORE INSERT ON claimhistory
FOR EACH ROW
BEGIN
    IF :NEW.history_id IS NULL THEN
        SELECT seq_claimhistory.NEXTVAL
        INTO :NEW.history_id
        FROM dual;
    END IF;
END;
/

-- ---------- 9. Notifications ("receive decisions", "info requested", "claimant replied") ----------
CREATE TABLE notifications (
    notification_id NUMBER NOT NULL,
    user_id          NUMBER NOT NULL,
    claim_id         VARCHAR2(12) NOT NULL,
    message          VARCHAR2(500) NOT NULL,
    is_read          NUMBER(1) DEFAULT 0 NOT NULL,
    created_on       TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,

    CONSTRAINT pk_notifications PRIMARY KEY (notification_id),

    CONSTRAINT fk_notif_user
        FOREIGN KEY (user_id) REFERENCES userdetails(user_id),

    CONSTRAINT fk_notif_claim
        FOREIGN KEY (claim_id) REFERENCES claimdetails(claim_id),

    CONSTRAINT chk_notif_read CHECK (is_read IN (0, 1))
);

CREATE INDEX ix_notif_user ON notifications (user_id, is_read);

CREATE SEQUENCE seq_notifications
START WITH 1
INCREMENT BY 1;

CREATE OR REPLACE TRIGGER trg_notifications
BEFORE INSERT ON notifications
FOR EACH ROW
BEGIN
    IF :NEW.notification_id IS NULL THEN
        SELECT seq_notifications.NEXTVAL
        INTO :NEW.notification_id
        FROM dual;
    END IF;
END;
/

-- ---------- 10. Back-fill a first timeline entry for claims that already exist ----------
INSERT INTO claimhistory (claim_id, from_status, to_status, changed_by, note, changed_on)
SELECT c.claim_id, 'NONE', 'SUBMITTED', p.user_id, 'Claim registered by claimant', c.created_on
  FROM claimdetails c JOIN policydetails p ON p.policy_number = c.policy_number;

COMMIT;

-- Staff logins (officer1, officer2, manager1) are created by the Spring Boot app on start-up
-- (BCrypt hashes cannot be produced in plain SQL) -- see WorkflowDemoSeeder.
