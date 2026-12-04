\# Chubb Claims Management Platform



A full-stack claims management application built using Java Spring Boot, Angular, and Oracle Database.



\## 1. Project Overview



Chubb APAC processes motor and property insurance claims across multiple markets. Traditional claim handling can involve phone calls, emails, spreadsheets, and limited visibility into claim progress.



This project aims to provide a centralized platform where claimants can submit and track claims, while claims staff can manage policies and claim information efficiently.



\## 2. Key Features



\### Authentication

\- User login.

\- JWT-based authentication.

\- Protected application routes.



\### Policy Management

\- View policy information.

\- Retrieve policy details.

\- Associate claims with policy information.



\### Claims Management

\- Submit a new claim.

\- Capture incident information.

\- Record nature and location of loss.

\- Record incident date and time.

\- Provide claim remarks and estimated loss amount.

\- View submitted claims and their status.



\### Application Security

\- JWT authentication.

\- Backend request authorization.

\- Configurable CORS origins.

\- Environment-based configuration for sensitive values.



\## 3. Technology Stack



| Layer | Technologies |

|---|---|

| Frontend | Angular, TypeScript, HTML, CSS |

| Backend | Java, Spring Boot |

| ORM | Spring Data JPA, Hibernate |

| Database | Oracle Database |

| Authentication | Spring Security concepts, JWT |

| Build Tool | Maven, npm |

| Version Control | Git, GitHub |



\## 4. Project Architecture



```text

&#x20;                Angular Frontend

&#x20;                 localhost:4200

&#x20;                       |

&#x20;                       | REST API

&#x20;                       |

&#x20;                Spring Boot Backend

&#x20;                 localhost:1010

&#x20;                       |

&#x20;            -----------------------

&#x20;            |          |          |

&#x20;         Security   Services   Controllers

&#x20;            |          |          |

&#x20;            |       Repositories  |

&#x20;            |          |          |

&#x20;            -----------------------

&#x20;                       |

&#x20;                 Oracle Database

```



\## 5. Project Structure



```text

chubb-claims-project/

│

├── README.md

├── AI\_WORKING\_JOURNAL.md

├── .gitignore

│

├── claims-backend/

│   ├── oracle/

│   │   └── schema.sql

│   ├── src/main/java/com/chubb/claims/

│   │   ├── config/

│   │   ├── domain/

│   │   ├── dto/

│   │   ├── repo/

│   │   ├── security/

│   │   ├── seed/

│   │   ├── service/

│   │   └── web/

│   ├── src/main/resources/

│   │   └── application.yml

│   └── pom.xml

│

└── claims-frontend/

&#x20;   ├── src/app/

&#x20;   │   ├── claims/

&#x20;   │   ├── core/

&#x20;   │   ├── login/

&#x20;   │   ├── models/

&#x20;   │   ├── policies/

&#x20;   │   ├──

