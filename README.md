CHUBB Claims Management System

1. Project Overview

The CHUBB Claims Management System is a full-stack web application designed to manage the insurance claim process.

The application supports different user roles, including claimants, claims officers, and managers. It provides functionality for submitting claims, tracking claim status, processing assessments, and managing claim-related activities.

The goal is to provide a structured and transparent claim management process through a user-friendly interface and RESTful backend services.

 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular, TypeScript, HTML, CSS |
| Backend | Java 17, Spring Boot 3 |
| API | RESTful Web Services |
| Database | Oracle Database |
| Messaging | Apache Kafka |
| Security | Spring Security, JWT |
| Build Tool | Maven, npm |
| Deployment | Docker, Nginx |

 3. Application Architecture

The application follows a layered architecture.

```text
                 Angular Frontend
                        |
                        | HTTP / REST APIs
                        |
                Spring Boot Backend
                        |
             -------------------------
             |           |           |
          Controller   Service    Security
                         |
                     Repository
                         |
                   Oracle Database
                         
                Kafka Messaging
                  (Event Processing)
```

#Main Components

Frontend
- Provides the user interface for claimants, officers, and managers.
- Communicates with backend services using REST APIs.
- Displays claim information and workflow status.

Backend
- Exposes REST APIs using Spring Boot.
- Handles business logic and claim processing.
- Applies authentication and authorization.
- Communicates with the Oracle database.

Database
- Stores user, policy, claim, assessment, decision, settlement, and notification information.

Kafka
- Supports asynchronous communication for event-driven processing and notifications.

 4. Main Functionalities

# Claimant
- User login and authentication.
- View policy information.
- Submit insurance claims.
- Track claim status.
- View claim-related updates and notifications.

# Claims Officer
- View assigned claims.
- Review claim information.
- Assess claims.
- Process claim decisions.
- Update claim workflow information.

# Manager
- Monitor claim processing activities.
- View claim-related information and workload.
- Monitor outstanding claim liability, where supported by the application.

 5. Project Structure

```text
chubb-claims-project/
│
├── claims-backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── Dockerfile
│
├── claims-frontend/
│   ├── src/
│   ├── package.json
│   ├── angular.json
│   └── Dockerfile
│
├── docs/
│   ├── architecture.md
│   └── ai-working-journal.md
│
└── README.md
```

 6. Prerequisites

Install the following software before running the application:

- Java 17
- Maven
- Node.js and npm
- Angular CLI
- Oracle Database
- Docker Desktop (for container deployment)
- Git

Apache Kafka is required for the messaging functionality.

 7. Backend Setup

# Step 1: Navigate to the backend

```bash
cd claims-backend
```

# Step 2: Configure the database

Update `src/main/resources/application.yml` with your local Oracle database configuration.

Example:

```yaml
spring:
  datasource:
    url: jdbc:oracle:thin:@localhost:1521:XE
    username: YOUR_DB_USERNAME
    password: YOUR_DB_PASSWORD
    driver-class-name: oracle.jdbc.OracleDriver
```

Use your own local database credentials. Do not commit real passwords or secrets to Git.

# Step 3: Build the application

```bash
mvn clean install
```

# Step 4: Run the application

```bash
mvn spring-boot:run
```

The backend runs on the port configured by `server.port` in the application configuration.

For the current Docker setup, the backend listens on port `1010`.

 8. Frontend Setup

# Step 1: Navigate to the frontend

```bash
cd claims-frontend
```

# Step 2: Install dependencies

```bash
npm install
```

# Step 3: Start Angular

```bash
npx ng serve
```

Open the application:

```text
http://localhost:4200
```

Ensure that the frontend API base URL points to the running backend.

 9. Docker Deployment

Docker can be used to package and run the frontend and backend applications.

# Backend Docker Image

From the project root:

```bash
cd claims-backend
docker build -t claims-backend:latest .
```

Run the backend container with your database configuration:

```bash
docker run -d \
  --name claims-backend \
  -p 1010:1010 \
  -e SPRING_DATASOURCE_URL="jdbc:oracle:thin:@host.docker.internal:1521:XE" \
  -e SPRING_DATASOURCE_USERNAME="YOUR_DB_USERNAME" \
  -e SPRING_DATASOURCE_PASSWORD="YOUR_DB_PASSWORD" \
  -e JAVA_TOOL_OPTIONS="-Duser.timezone=UTC" \
  claims-backend:latest
```

# Frontend Docker Image

Navigate to the frontend directory:

```bash
cd claims-frontend
```

Build the image:

```bash
docker build -t claims-frontend:latest .
```

Run the frontend container:

```bash
docker run -d \
  --name claims-frontend \
  -p 4200:80 \
  claims-frontend:latest
```

Open the frontend:

```text
http://localhost:4200
```

Note: Ensure the backend is reachable from the frontend container and that the database and Kafka configurations are correct. The Docker commands above are examples for local development, not production deployment instructions.

 10. API Testing

REST APIs can be tested using Postman.

Example authentication endpoint:

```http
POST http://localhost:1010/api/auth/login
```

Use the appropriate request body and credentials configured in the application.

For authenticated APIs, include the JWT token in the request header:

```http
Authorization: Bearer <your-jwt-token>
```

Refer to the backend controllers for the complete list of available API endpoints.

 11. Security Considerations

- JWT-based authentication.
- Role-based authorization.
- Protected backend endpoints.
- Database credentials and JWT secrets should be provided through secure configuration.
- Sensitive information should not be committed to the source repository.

 12. Future Improvements

Potential improvements include:

- Unit and integration test coverage.
- API documentation using Swagger/OpenAPI.
- Improved Kafka retry and failure handling.
- Centralized logging and monitoring.
- CI/CD pipeline integration.
- Production-grade secrets management and deployment configuration.

 13. Conclusion

The CHUBB Claims Management System demonstrates a full-stack application using Angular, Java, Spring Boot, Oracle Database, and Kafka.

The project focuses on modular backend development, REST API integration, role-based access, claim workflow management, and container-based deployment.

---

Project: CHUBB Claims Management System  
Backend: Java 17 / Spring Boot  
Frontend: Angular  
Database: Oracle  
Messaging: Apache Kafka