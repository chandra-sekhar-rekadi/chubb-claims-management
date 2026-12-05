\# Chubb Claims Management – Application Architecture



\## 1. Overview



The Chubb Claims Management application follows a three-layer architecture:



1\. Angular frontend

2\. Spring Boot backend

3\. Oracle database



The frontend communicates with the backend through REST APIs. The backend handles business logic, authentication, and database operations.



\## 2. High-Level Architecture



```text

&#x20;             USER

&#x20;               |

&#x20;               v

&#x20;       ANGULAR FRONTEND

&#x20;        localhost:4200

&#x20;               |

&#x20;               | HTTP / REST API

&#x20;               v

&#x20;       SPRING BOOT BACKEND

&#x20;        localhost:1010

&#x20;               |

&#x20;      ---------------------

&#x20;      |         |         |

&#x20;      v         v         v

&#x20; Controllers Services  Security

&#x20;      |         |         |

&#x20;      |         v         |

&#x20;      |     Repositories  |

&#x20;      |         |         |

&#x20;      ---------------------

&#x20;               |

&#x20;               v

&#x20;         ORACLE DATABASE

```



\## 3. Frontend Architecture



Technology: Angular and TypeScript.



The frontend source code is organized into the following modules:



| Folder | Responsibility |

|---|---|

| claims | Claim intimation and claim listing |

| core | API configuration, authentication, guards and interceptors |

| login | User login |

| models | Application data models |

| policies | Policy information |

| services | API communication |

| shell | Main application layout |



\### Frontend Request Flow



1\. User interacts with the Angular application.

2\. Angular components collect user input.

3\. Services communicate with backend REST APIs.

4\. Authentication interceptor handles authentication-related requests.

5\. The response is processed and displayed in the application.



\## 4. Backend Architecture



Technology: Java and Spring Boot.



The backend follows a layered structure.



| Package | Responsibility |

|---|---|

| config | Application configuration |

| domain | Entity classes |

| dto | Request and response objects |

| repo | Database repositories |

| security | Authentication-related components |

| seed | Demo data initialization |

| service | Business logic |

| web | REST controllers and exception handling |



\### Backend Request Flow



1\. Angular sends an HTTP request.

2\. Backend controller receives the request.

3\. Service layer processes business logic.

4\. Repository layer communicates with Oracle.

5\. Backend returns an HTTP response.

6\. Angular displays the result.



\## 5. Authentication Architecture



The project contains JWT-related components.



Backend:

\- AuthController

\- AuthService

\- JwtService

\- AuthInterceptor



Frontend:

\- AuthService

\- AuthInterceptor

\- AuthGuard



Authentication-related requests are handled by these components. Verify the exact token validation and authorization rules against the implementation before extending this documentation.



\## 6. Database Architecture



Oracle Database is used for persistent data storage.



The project includes the database schema script at:



`claims-backend/oracle/schema.sql`



JPA and Hibernate are used for database interaction.



The domain package contains:

\- Claim

\- Policy

\- UserAccount

\- NatureOfLoss

\- PolicyStatus



\## 7. Error Handling



The backend contains:

\- ApiException

\- ApiExceptionHandler



These components are used for application exception handling.



\## 8. Application Configuration



Backend configuration is maintained in:



`claims-backend/src/main/resources/application.yml`



Environment variables are used for database credentials and JWT secret configuration.



\## 9. Application URLs



| Application | URL |

|---|---|

| Angular frontend | http://localhost:4200 |

| Spring Boot backend | http://localhost:1010 |



\## 10. Future Architecture Improvements



\- Introduce automated integration testing.

\- Add role-based access control where required.

\- Add centralized application logging.

\- Introduce monitoring and health checks.

\- Improve API documentation with OpenAPI/Swagger.



\## 11. Conclusion



The application uses Angular for the user interface, Spring Boot for backend processing, and Oracle Database for data persistence. Its layered structure separates presentation, business logic, security, and database operations.

