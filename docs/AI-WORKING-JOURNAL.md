AI Working Journal



CHUBB Claims Management System



1\. Project Overview



Project: CHUBB Claims Management System

Architecture: Full-Stack, REST-based application with event-driven integration

Backend: Java 17, Spring Boot 3, Spring Data JPA

Frontend: Angular

Database: Oracle

Messaging: Apache Kafka

Deployment: Docker, Nginx



Purpose



The objective was to develop a claims management platform that supports different business roles, including claimants, claims officers, and managers.



The application covers claim submission, claim tracking, assignment, assessment, decision-making, notifications, and management visibility.



AI was used as an engineering assistant for architecture discussions, implementation guidance, code review, troubleshooting, and documentation. All suggestions were evaluated against the project requirements and actual application behavior.



2\. Architecture and Design Decisions



AI questions:



How should the claims management application be decomposed into functional modules?



Which operations should use synchronous REST APIs?



Where is asynchronous event-driven communication appropriate?



How should claimant, officer, and manager responsibilities be separated?



AI suggestions:



Separate frontend and backend responsibilities.



Organize backend functionality into controller, service, repository, and DTO layers.



Use REST APIs for request-response operations.



Consider Kafka for asynchronous notifications and event processing.



Enforce role-based access to business functionality.



Decision: Accepted with evaluation.



I adopted a layered Spring Boot architecture with Angular as the frontend and Oracle as the persistence layer.



REST APIs handle operations that require an immediate response, while Kafka provides an asynchronous communication mechanism for suitable background activities.



Role-based access is used to separate business capabilities.



Engineering reasoning:



The architecture keeps business logic independent of presentation concerns and provides clear boundaries between API handling, business operations, and persistence.



I avoided introducing additional infrastructure or distributed services without a clear requirement.



3\. Backend Engineering and API Design



AI questions:



How should REST APIs be designed for claim lifecycle operations?



How can business logic be separated from controller classes?



How should request validation and exception handling be implemented?



How can API responses remain consistent?



AI suggestions:



Use dedicated DTOs for request and response contracts.



Keep controllers focused on HTTP handling.



Implement business rules in service classes.



Use repositories for persistence operations.



Apply centralized exception handling.



Use appropriate HTTP status codes.



Decision: Accepted and adapted.



The backend follows a layered design:



Controllers expose REST endpoints.



Services implement business operations.



Repositories manage database access.



DTOs define API request and response structures.



I considered API responsibilities in terms of claim submission, assignment, assessment, decisions, and claim tracking.



Engineering reasoning:



This approach reduces coupling, improves maintainability, and makes individual business operations easier to test.



4\. Database Design and Performance



AI questions:



How should claim-related entities and relationships be organized?



How can slow database queries be investigated?



When should database indexes be introduced?



What should be considered when using JPA with Oracle?



AI suggestions:



Identify entity relationships based on business ownership.



Avoid unnecessary database access.



Review SQL execution plans for expensive queries.



Introduce indexes based on actual query patterns.



Use connection pooling.



Decision: Accepted with practical consideration.



Oracle is used as the relational database. The data model covers users, policies, claims, assignments, assessments, decisions, settlements, information requests, claim history, and notifications.



HikariCP is used for database connection pooling.



I considered indexing frequently queried columns and reviewing query patterns rather than adding indexes indiscriminately.



Engineering reasoning:



Indexes can improve read performance but also introduce storage and write overhead. Database optimization should be based on query behavior and execution plans.



5\. Claim Lifecycle and Business Workflow



AI questions:



How should a claim move through its lifecycle?



How can claim assignment and assessment be represented?



How should additional information requests and claim decisions be handled?



How can claimants and officers see the appropriate information?



AI suggestions:



Represent claim processing as explicit business states.



Maintain claim history for traceability.



Separate assignment, assessment, and decision responsibilities.



Provide role-specific access to workflow operations.



Decision: Accepted and adapted to the application.



The application data model includes separate responsibilities for claim assignment, assessment, decisions, settlements, information requests, and claim history.



Engineering reasoning:



Separating workflow responsibilities improves traceability and makes it easier to understand how a claim progresses through the system.



Actual workflow transitions and permissions must be validated against the implemented business rules.



6\. Event-Driven Communication



AI questions:



When should Kafka be used instead of synchronous REST communication?



How should notification processing be separated from the main business request?



What reliability considerations apply to asynchronous processing?



AI suggestions:



Use Kafka for suitable asynchronous events.



Avoid making the main API request wait for non-critical background work.



Consider retries, duplicate processing, and consumer failures.



Keep event payloads focused on relevant business information.



Decision: Accepted as an architectural approach.



Kafka is included in the application architecture for asynchronous notification-related communication.



Engineering reasoning:



Asynchronous processing can reduce coupling between the main business workflow and notification delivery.



For a production-grade implementation, I would also evaluate idempotent consumers, retry policies, dead-letter handling, event versioning, and transactional outbox patterns.



These are reliability considerations and should only be described as implemented when verified in the code.



7\. Security and Access Control



AI questions:



How should authentication and authorization be handled?



How can role-specific API access be enforced?



What should be considered when managing JWT tokens?



AI suggestions:



Use Spring Security.



Apply JWT-based authentication.



Validate authorization at protected endpoints.



Avoid exposing sensitive information in API responses.



Keep secrets outside source code.



Decision: Accepted with security considerations.



JWT-based authentication and role-oriented access are part of the application design.



Engineering reasoning:



Authentication confirms the user's identity, while authorization determines which business operations the user can perform.



For production deployment, secrets must be managed securely, tokens must be validated correctly, and sensitive operations must have appropriate authorization checks.



8\. Error Handling and Production Troubleshooting



AI questions:



How should application startup failures be diagnosed?



How can database connection issues be isolated?



How should service failures and API errors be investigated?



How can Docker logs help identify configuration problems?



AI suggestions:



Analyze exception stack traces.



Check database connectivity independently.



Validate application configuration.



Inspect container logs and port mappings.



Avoid changing multiple configurations without identifying the root cause.



Decision: Accepted and validated through troubleshooting.



During Docker deployment, I encountered several startup and connectivity issues.



Issue 1 – Oracle connectivity



The backend initially attempted to connect to Oracle using localhost.



Inside a Docker container, localhost refers to the container itself.



I changed the datasource hostname to host.docker.internal to reach Oracle running on the Windows host.



Issue 2 – Oracle timezone compatibility



The application encountered:



ORA-01882: timezone region not found



I investigated the timezone configuration and used the JVM option:



\-Duser.timezone=UTC



The application subsequently established the Oracle connection.



Issue 3 – Docker port mapping



Tomcat startup logs showed that the application was listening on port 1010, while the initial Docker mapping forwarded traffic to port 9090.



I compared the application port with the container port mapping and corrected the mapping to:



1010:1010



Engineering reasoning:



I used logs and runtime configuration to isolate the issues instead of making unrelated code changes.



This reinforced the importance of understanding the difference between host networking, container networking, and application-level port configuration.



9\. Frontend Build and Containerization



AI questions:



How should Angular be prepared for production?



How can Angular be served efficiently in Docker?



What is the role of Nginx in frontend deployment?



AI suggestions:



Generate an optimized Angular production build.



Use a multi-stage Docker build.



Use Nginx to serve static frontend assets.



Keep frontend and backend deployment responsibilities separate.



Decision: Accepted and implemented.



I generated the Angular production build and created a Docker image using Node.js for the build stage and Nginx for the runtime stage.



The frontend is exposed through port 4200.



The backend is exposed through port 1010.



Engineering reasoning:



A multi-stage build avoids including the Node.js build environment in the final Nginx image, reducing runtime image size and separating build-time dependencies from runtime dependencies.



10\. AI Suggestions Challenged or Modified



I did not treat AI-generated recommendations as final engineering decisions.



Examples:



Docker database hostname: I verified that localhost inside a container does not refer to the Windows host and changed the Oracle connection hostname.



Timezone configuration: I used the actual Oracle error message to investigate timezone compatibility rather than changing Hibernate dialect settings without evidence.



Port mapping: I compared Tomcat startup logs against Docker port mappings and corrected the mismatch.



Angular build path: I inspected the generated dist directory before configuring the Nginx image.



Deployment architecture: I chose a straightforward Docker-based deployment rather than introducing Kubernetes or unnecessary infrastructure for the assessment scope.



Overall reasoning:



AI was used to accelerate investigation and explore implementation options. Final decisions were based on application requirements, source code, configuration, and runtime verification.



11\. Areas for Further Engineering Improvement



The following areas are candidates for additional validation and improvement:



Automated unit and integration testing.



API contract validation and OpenAPI documentation.



Kafka retry and dead-letter handling.



Idempotent event processing.



Transactional outbox for reliable event publication.



Centralized logging and monitoring.



Database query plan analysis and performance testing.



Docker Compose orchestration.



Secure environment-based configuration.



These are improvement opportunities, not claims that every item is already implemented.



12\. Final Reflection



AI assisted me with technical exploration, implementation guidance, troubleshooting, and documentation.



I evaluated its recommendations based on the application architecture and actual runtime behavior.



I remained responsible for the technical decisions, configuration changes, implementation validation, and final application behavior.



The objective was not simply to generate code using AI, but to use AI as an engineering assistant while maintaining ownership of the solution.

