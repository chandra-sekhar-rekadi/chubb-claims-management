\# Chubb Claims Management – Database Documentation



\## 1. Database Overview



The application uses Oracle Database for storing user, policy, and claim information.



The database schema contains three main tables:



1\. `userdetails`

2\. `policydetails`

3\. `claimdetails`



\## 2. Database Tables



\### 2.1 userdetails



Stores application user and login information.



| Column | Data Type | Description |

|---|---|---|

| user\_id | NUMBER | Primary key, identity column |

| username | VARCHAR2(50) | Unique username |

| password\_hash | VARCHAR2(100) | BCrypt password hash |

| full\_name | VARCHAR2(100) | User's full name |

| email | VARCHAR2(100) | Email address |

| created\_on | DATE | Account creation date |



\*\*Constraints:\*\*

\- Primary key: `user\_id`

\- Unique constraint: `username`

\- Password is stored as a hash, not plain text.



\### 2.2 policydetails



Stores insurance policy information.



| Column | Data Type | Description |

|---|---|---|

| policy\_number | VARCHAR2(20) | Primary key |

| user\_id | NUMBER | References userdetails |

| policy\_status | VARCHAR2(10) | ACTIVE or EXPIRED |

| issue\_date | DATE | Policy issue date |

| expiry\_date | DATE | Policy expiry date |

| policy\_holder\_name | VARCHAR2(100) | Policy holder name |

| lob\_name | VARCHAR2(50) | Line of business |

| product\_name | VARCHAR2(100) | Insurance product |



\*\*Constraints:\*\*

\- Primary key: `policy\_number`

\- Foreign key: `user\_id` references `userdetails(user\_id)`

\- Policy status must be ACTIVE or EXPIRED.

\- Expiry date must be later than issue date.



\*\*Index:\*\*

\- `ix\_policy\_user` on `user\_id`



\### 2.3 claimdetails



Stores insurance claim and incident information.



| Column | Data Type | Description |

|---|---|---|

| claim\_id | VARCHAR2(12) | Primary key |

| policy\_number | VARCHAR2(20) | References policydetails |

| loss\_date | DATE | Incident date |

| loss\_time | VARCHAR2(5) | Incident time in HH24:MI |

| nature\_of\_loss | VARCHAR2(20) | Type of incident |

| loss\_location | VARCHAR2(200) | Incident location |

| remarks | VARCHAR2(1000) | Claim remarks |

| contact\_number | VARCHAR2(15) | Contact number |

| approx\_loss\_amount | NUMBER(14,2) | Estimated loss amount |

| created\_on | TIMESTAMP | Claim creation timestamp |



\*\*Constraints:\*\*

\- Primary key: `claim\_id`

\- Foreign key: `policy\_number` references `policydetails(policy\_number)`

\- Claim ID must contain `C` followed by 11 digits.

\- Nature of loss must be FIRE, ACCIDENT, LEAKAGE, or SHORTAGE.

\- Loss time must follow HH24:MI format.

\- Contact number must contain 10 digits.

\- Estimated loss amount must be greater than zero.



\*\*Indexes:\*\*

\- `ix\_claim\_policy` on `policy\_number`

\- `ix\_claim\_lossdt` on `loss\_date`



\## 3. Entity Relationships



The database uses the following relationships:



\- One user can have multiple policies.

\- Each policy belongs to one user.

\- One policy can have multiple claims.

\- Each claim belongs to one policy.



\### ER Diagram



```text

USERDETAILS

\------------

PK user\_id

&#x20;  username

&#x20;  password\_hash

&#x20;  full\_name

&#x20;  email

&#x20;  created\_on

&#x20;      |

&#x20;      | 1

&#x20;      |

&#x20;      | Many

POLICYDETAILS

\-------------

PK policy\_number

FK user\_id

&#x20;  policy\_status

&#x20;  issue\_date

&#x20;  expiry\_date

&#x20;  policy\_holder\_name

&#x20;  lob\_name

&#x20;  product\_name

&#x20;      |

&#x20;      | 1

&#x20;      |

&#x20;      | Many

CLAIMDETAILS

\------------

PK claim\_id

FK policy\_number

&#x20;  loss\_date

&#x20;  loss\_time

&#x20;  nature\_of\_loss

&#x20;  loss\_location

&#x20;  remarks

&#x20;  contact\_number

&#x20;  approx\_loss\_amount

&#x20;  created\_on

```



\## 4. Database Validation



The schema uses Oracle constraints to maintain data quality:



\- PRIMARY KEY prevents duplicate primary-key values.

\- FOREIGN KEY maintains relationships between tables.

\- UNIQUE prevents duplicate usernames.

\- CHECK constraints validate policy status, dates, claim ID, loss type, time, phone number, and estimated loss amount.

\- NOT NULL ensures required fields contain values.



\## 5. Indexing



The schema defines indexes to support common lookups:



| Index | Table | Column |

|---|---|---|

| ix\_policy\_user | policydetails | user\_id |

| ix\_claim\_policy | claimdetails | policy\_number |

| ix\_claim\_lossdt | claimdetails | loss\_date |



\## 6. Database Setup



The SQL script is available at:



`claims-backend/oracle/schema.sql`



Run the script as the application schema owner after connecting to the appropriate Oracle database or pluggable database.



The schema header specifies Oracle 12c or later because it uses identity columns.



\## 7. Database Security



\- Store BCrypt password hashes instead of plain-text passwords.

\- Use a dedicated application database user.

\- Keep database credentials outside source code.

\- Grant only the database privileges required by the application.



\## 8. Conclusion



The Oracle schema separates user, policy, and claim information into three related tables. Primary keys, foreign keys, indexes, and check constraints help maintain data integrity and support claim management operations.

