# Chubb Claims Management System – Architecture

## 1. Project Overview

The Chubb Claims Management System is a full-stack web application designed to simplify and manage the insurance claim lifecycle.

The application provides a single platform for three types of users:

- **Claimant:** Registers claims, tracks claim progress, responds to information requests, and receives notifications.
- **Claims Officer:** Views incoming claims, assigns claims, assesses losses, requests additional information, and makes claim decisions.
- **Manager:** Monitors team workload, claim status, performance, and outstanding liability exposure.

The main objective is to improve claim processing, provide transparency to customers, and help claims staff manage their work efficiently.

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular, TypeScript, HTML, CSS |
| Backend | Java, Spring Boot |
| API Communication | REST APIs |
| Authentication | Spring Security, JWT |
| Database | Oracle Database |
| Database Access | JDBC / Spring Data JPA (as applicable) |
| Messaging | Apache Kafka |
| Containerization | Docker |
| Build Tool | Maven |
| Version Control | Git and GitHub |

## 3. High-Level Architecture

The application follows a layered architecture with an Angular frontend, Spring Boot backend, Oracle database, and Kafka messaging.

```text
                 USERS
                    |
          +---------+---------+
          |                   |
       Claimant          Staff / Manager
          |                   |
          +---------+---------+
                    |
             Angular Frontend
                    |
                REST APIs
                    |
          Spring Boot Backend
                    |
        +-----------+-----------+
        |           |           |
    Controller   Service     Security
        |           |           |
        +-----------+-----------+
                    |
              Repository /
              JDBC Layer
                    |
             Oracle Database
                    |
              Kafka Producer
                    |
              Kafka Topic
              claims.events
                    |
             Kafka Consumer
                    |
          Notification Service
                    |
             Notifications
                    |
              Oracle Database
```

## 4. Frontend Architecture

The frontend is developed using Angular.

A single Angular application supports all three user roles.

Main frontend modules:

- Authentication and Login
- Claim Intimation
- Claim Tracking
- Claim List
- Staff Claim Management
- Claim Assessment
- Notifications
- Role-Based Navigation

### Role-Based Access

The application uses role-based navigation and route guards.

Supported roles:

- CLAIMANT
- OFFICER
- MANAGER

After login, the application identifies the user's role and displays the appropriate screens and actions.

JWT tokens are used to authenticate requests to the backend.

## 5. Backend Architecture

The backend is developed using Java and Spring Boot.

The application uses a layered architecture.

### Controller Layer

Responsible for receiving HTTP requests and returning API responses.

Examples:

- Authentication Controller
- Claim Tracking Controller
- Staff Claim Controller
- Notification Controller

### Service Layer

Contains the business logic.

Main services:

- AuthService
- ClaimService
- ClaimQueryService
- ClaimWorkflowService
- NotificationService

### Domain Layer

Contains the main business entities and domain models.

Examples:

- Claim
- UserAccount
- ClaimStatus
- Decision
- Role

### Security Layer

Spring Security and JWT are used to secure backend APIs.

Responsibilities:

- User authentication
- JWT token validation
- Role-based authorization
- Protecting restricted API endpoints

## 6. Database Architecture

Oracle Database is used for persistent data storage.

The database contains the following main tables:

| Table | Responsibility |
|---|---|
| USERDETAILS | Stores user and login information |
| POLICYDETAILS | Stores insurance policy information |
| CLAIMDETAILS | Stores claim details and current status |
| CLAIMASSIGNMENT | Stores claim officer assignments |
| CLAIMASSESSMENT | Stores assessment information |
| CLAIMDECISION | Stores approval or rejection decisions |
| CLAIMSETTLEMENT | Stores payment and settlement information |
| CLAIMINFOREQUEST | Stores additional information requests |
| CLAIMINFORESPONSE | Stores claimant responses |
| CLAIMHISTORY | Maintains the claim status timeline |
| NOTIFICATIONS | Stores user notifications |

### Database Relationships

- One user can have multiple policies.
- One policy can have multiple claims.
- One claim can have one assigned officer at a time.
- One claim can have one assessment record.
- One claim can have one final decision record.
- One claim can have one settlement record.
- One claim can have multiple information requests.
- One information request can have one response.
- One claim can have multiple history entries.
- One user can receive multiple notifications.

Primary keys, foreign keys, check constraints, sequences, triggers, and indexes are used to maintain data integrity and improve query performance.

## 7. Claim Lifecycle

The claim lifecycle follows these statuses:

```text
SUBMITTED
    |
    v
UNDER_REVIEW
    |
    +------> INFO_REQUESTED
    |              |
    |              v
    |         UNDER_REVIEW
    |
    v
ASSESSED
    |
    +------> APPROVED
    |           |
    |           v
    |         SETTLED
    |
    +------> REJECTED
```

### Workflow Explanation

1. The claimant submits a new claim.
2. The claim is saved with SUBMITTED status.
3. A claims officer picks up the claim.
4. The officer reviews the claim details.
5. If additional details are required, the officer requests information.
6. The claimant provides the requested information.
7. The officer assesses the claim.
8. The officer approves or rejects the claim.
9. Approved claims proceed to settlement.
10. Claim history records the status changes throughout the process.

## 8. REST API Communication

REST APIs are used for synchronous communication between Angular and Spring Boot.

Examples of operations:

- User login
- Claim submission
- Claim tracking
- Claim assignment
- Claim assessment
- Claim approval or rejection
- Additional information requests and responses
- Notification retrieval

REST was selected for operations where the frontend needs an immediate response from the backend.

## 9. Kafka Architecture

Apache Kafka is used for asynchronous notification processing.

The application uses the Kafka topic:

`claims.events`

The notification consumer group is:

`claims-notifications`

### Event Flow

```text
Claim Workflow Service
          |
          v
     Kafka Producer
          |
          v
     claims.events
          |
          v
    Kafka Consumer
          |
          v
  Notification Service
          |
          v
  Oracle Notifications
```

### Why Kafka?

Kafka helps separate claim processing from notification processing.

For example, when a claim is submitted or its status changes:

1. The claim workflow service performs the business operation.
2. An event is published to Kafka.
3. The notification consumer receives the event.
4. The notification service creates a notification.
5. The claimant or staff member can retrieve the notification.

This approach supports asynchronous processing and reduces direct dependency between claim operations and notification handling.

## 10. Authentication and Authorization

The application uses JWT-based authentication.

Login flow:

1. The user enters their username and password.
2. Spring Boot validates the credentials.
3. The password hash is checked.
4. A JWT token is generated.
5. Angular stores the authentication state and sends the token with protected API requests.
6. The backend validates the token and checks the user's role.

Passwords are stored as BCrypt hashes rather than plain text.

## 11. Performance and Data Integrity

The application uses the following approaches:

- Database indexes on frequently queried columns.
- Foreign keys to maintain relationships.
- Check constraints to validate important data.
- Transactions for operations that require consistent database updates.
- Pagination for large claim lists where implemented.
- Kafka for asynchronous notification processing.

Important indexes include:

- Policy user ID
- Claim policy number
- Claim loss date
- Claim status
- Assigned officer
- Claim history
- User notifications

## 12. Error Handling and Logging

The backend uses exception handling to manage application errors.

Logging helps identify issues during development and troubleshooting.

Important areas include:

- Authentication failures
- Invalid requests
- Database errors
- Claim workflow errors
- Kafka producer and consumer errors

## 13. Deployment and Local Setup

The project can be started locally using the following components:

1. Oracle Database
2. Kafka broker using Docker
3. Spring Boot backend
4. Angular frontend

The backend is built using Maven.

The frontend is installed and started using npm and Angular CLI.

The Kafka broker is configured through Docker Compose.

## 14. Future Improvements

The following improvements can be considered:

- Implement a complete manager dashboard with team workload and performance metrics.
- Add outstanding liability exposure calculations based on pending claims and assessed amounts.
- Introduce automated integration and end-to-end tests.
- Add retry and dead-letter topic handling for failed Kafka events.
- Introduce the transactional outbox pattern to ensure reliable event publishing.
- Add API documentation using OpenAPI/Swagger.
- Add monitoring and health checks.
- Implement production-grade deployment and CI/CD pipelines.
- Improve audit logging and operational monitoring.

## 15. Architecture Summary

The Chubb Claims Management System uses Angular for the user interface, Java Spring Boot for backend business logic, Oracle Database for persistent storage, and Apache Kafka for asynchronous notifications.

REST APIs handle synchronous frontend communication, while Kafka supports event-driven notification processing.

The application supports role-based access for claimants, claims officers, and managers through JWT authentication and authorization.

The architecture is designed to provide a clear claim lifecycle, maintain data consistency, and support future enhancements.