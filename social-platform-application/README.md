
# Social Platform – Microservices Application

A backend Social Media Platform built using **Java 17, Spring Boot, Spring Cloud, and Microservices Architecture**, implementing core social networking features such as user management, profiles, posts, feeds, follows, and notifications.

The application provides REST APIs for user registration, authentication, profile management, follow relationships, posts, likes, comments, personalized feeds and notifications.

It follows a distributed microservices architecture with centralized configuration, service discovery, API Gateway, JWT-based security, synchronous inter-service communication using OpenFeign, and asynchronous event-driven communication using Apache Kafka.

The project also incorporates Redis caching, MySQL database isolation, Flyway database migrations, transactional outbox processing, idempotency, optimistic locking, Docker Compose deployment, and Prometheus/Grafana monitoring.

The application is organized as a Maven multi-module project, with independently deployable services.

---

# Table of Contents

1. [Project Overview](#1-project-overview)
2. [Features](#2-features)
3. [Architecture Overview – HLD](#3-architecture-overview--hld)
4. [Microservices and Responsibilities](#4-microservices-and-responsibilities)
5. [High-Level Data Flow](#5-high-level-data-flow)
6. [Low-Level Design – LLD](#6-low-level-design--lld)
7. [Project Structure](#7-project-structure)
8. [Technology Stack](#8-technology-stack)
9. [Database Architecture](#9-database-architecture)
10. [API Reference](#10-api-reference)
11. [Authentication and Security](#11-authentication-and-security)
12. [Kafka – Event-Driven Architecture](#12-kafka--event-driven-architecture)
13. [Redis – Caching Strategy](#13-redis--caching-strategy)
14. [Design Patterns and Implementation Concepts](#14-design-patterns-and-implementation-concepts)
15. [Infrastructure and Monitoring](#15-infrastructure-and-monitoring)
16. [Running the Application Locally](#16-running-the-application-locally)
17. [Running with Docker Compose](#17-running-with-docker-compose)
18. [Testing with Postman](#18-testing-with-postman)
19. [Monitoring and Health Checks](#19-monitoring-and-health-checks)
20. [Configuration and Environment Variables](#20-configuration-and-environment-variables)
21. [Troubleshooting](#21-troubleshooting)
22. [Known Limitations and Future Improvements](#22-known-limitations-and-future-improvements)

---

# 1. Project Overview

The Social Platform is a backend application designed to demonstrate how a social networking application can be developed using independently deployable Spring Boot microservices.

The application supports the following major business capabilities:

- User registration, login and logout.
- JWT-based authentication and token refresh.
- User profile and account privacy management.
- Follow and unfollow functionality.
- Post creation, retrieval, update and deletion.
- Like and unlike functionality.
- Comment creation and retrieval.
- Personalized feed generation.
- Asynchronous notification processing.
- Redis-based caching.
- Event-driven communication using Apache Kafka.

The application uses a database-per-service approach to maintain service-level data ownership.

**Architectural principles:**

- Separation of business responsibilities.
- Independent service deployment.
- Centralized external configuration.
- Service discovery.
- Stateless JWT-based authentication.
- Synchronous and asynchronous service communication.
- Database versioning and schema management.
- Distributed event processing.
- Containerized deployment and monitoring.

The project currently provides backend REST APIs. It does not include a frontend application.

# 2. Features

## User Management and Authentication

- User registration with email and username uniqueness validation.
- User login using username or email and password.
- BCrypt password hashing.
- JWT access-token generation.
- Opaque refresh-token generation and storage in MySQL.
- Refresh-token rotation.
- Logout and refresh-token revocation.
- Retrieve authenticated user details.
- Update user profile information.
- Change account visibility between PUBLIC and PRIVATE.
- ACTIVE user status management.

## Profile Management

- Retrieve user profiles.
- Update profile information.
- Manage account privacy settings.
- Public and private profile visibility.
- Profile visibility validation.
- Follow and unfollow users.
- Retrieve followers.
- Retrieve following users.
- Pagination support for follower and following lists.

## Post Management

- Create text-based posts.
- Retrieve individual posts.
- Retrieve posts by author.
- Update existing posts.
- Delete posts.
- PUBLIC and other supported post visibility settings.
- Post ownership validation.
- Idempotency support for post creation.
- Optimistic locking to prevent concurrent update conflicts.

## Likes and Comments

- Like a post.
- Unlike a post.
- Create comments.
- Retrieve comments with pagination.
- Validate post availability and access permissions.
- Publish social activity events for asynchronous processing.

## Feed Management

- Retrieve a personalized home feed.
- Generate feed entries based on follow relationships.
- Process post and follow events asynchronously.
- Retrieve post details through OpenFeign.
- Apply Redis caching to feed-related data.

## Notification Management

- Generate notifications from social activities.
- Process events asynchronously using Kafka.
- Retrieve notifications for the authenticated user.
- Retrieve unread notification count.
- Mark notifications as read.
- Support notification types such as follow, like, comment and post-related activities where applicable.

## Monitoring and Observability

- Spring Boot Actuator health endpoints.
- Prometheus metrics collection.
- Grafana dashboards.
- Docker container health checks.
- Centralized infrastructure deployment using Docker Compose.

# 3. Architecture Overview – HLD

The application follows a microservices architecture where each service owns a specific business capability.

## 3.1 High-Level Architecture Diagram

```text
                    CLIENT APPLICATION
                       (Postman)
                           |
                           | HTTP / REST
                           |
                           v
                 +----------------------+
                 |      API GATEWAY     |
                 |       Port 8080      |
                 |                      |
                 | JWT Validation       |
                 | Request Routing      |
                 | Rate Limiting        |
                 +----------+-----------+
                            |
          +-----------------+------------------+
          |                 |                  |
          v                 v                  v
   +--------------+  +--------------+   +--------------+
   | USER SERVICE |  | POST SERVICE |   | FEED SERVICE |
   |    :8081     |  |    :8082     |   |    :8083     |
   +------+-------+  +------+-------+   +------+-------+
          |                 |                  |
          v                 v                  |
   +--------------+  +--------------+          |
   | social_user  |  | social_post  |          |
   |     _db      |  |     _db      |          |
   +--------------+  +--------------+          |
          |                 |                  |
          +-----------------+------------------+
                            |
                            v
                     +-------------+
                     | APACHE KAFKA|
                     |   :9092     |
                     +------+------+
                            |
                 +----------+-----------+
                 |                      |
                 v                      v
          +-------------+        +----------------+
          | FEED SERVICE|        |  NOTIFICATION   |
          |  CONSUMER   |        |    SERVICE     |
          +-------------+        |     :8084      |
                                 +-------+--------+
                                         |
                                         v
                                  +--------------+
                                  | social_       |
                                  | notifications |
                                  |     _db       |
                                  +--------------+

       +------------------------------------------------+
       |              SHARED INFRASTRUCTURE             |
       |                                                |
       | Eureka Service Registry          :8761         |
       | Spring Cloud Config Server       :8888         |
       | MySQL                            :3307         |
       | Redis                            :6379         |
       | Apache Kafka                     :9092         |
       +------------------------------------------------+

       +------------------------------------------------+
       |              MONITORING                         |
       |                                                |
       | Prometheus                       :9090         |
       | Grafana                          :3000         |
       +------------------------------------------------+
```

*Note: The diagram represents logical communication. Kafka producers and consumers are implemented within the respective services; it does not imply that every service directly communicates with every other service.*

## 3.2 Infrastructure Components

| Component | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Single entry point, JWT validation and routing |
| Config Server | 8888 | Centralized external configuration |
| Eureka Server | 8761 | Service registration and discovery |
| MySQL | 3307 external / 3306 internal | Relational database |
| Redis | 6379 | Distributed caching |
| Apache Kafka | 9092 | Event streaming |
| Prometheus | 9090 | Metrics collection |
| Grafana | 3000 | Monitoring dashboards |

## 3.3 Communication Types

The application uses two types of inter-service communication.

**Synchronous communication – OpenFeign**

Used when a service requires an immediate response from another service.

Examples:

- Post Service retrieves user information from User Service.
- Feed Service retrieves post details from Post Service.
- Feed Service retrieves user information from User Service.
- Notification Service resolves actor information through User Service.

**Asynchronous communication – Apache Kafka**

Used when a business operation should publish an event without waiting for downstream processing.

Examples:

- User follow activities.
- Post creation and updates.
- Likes and comments.
- Feed processing.
- Notification generation.

This separation reduces direct service dependencies and allows consumers to process events independently.

# 4. Microservices and Responsibilities

## 4.1 Infrastructure Services

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Request routing, JWT validation and rate limiting |
| Config Server | 8888 | Centralized application configuration |
| Service Registry | 8761 | Eureka service discovery |
| Common Library | Internal | Shared security utilities, JWT, events, enums and exceptions |

## 4.2 Business Services

| Service | Port | Database | Responsibility |
|---|---:|---|---|
| User Service | 8081 | social_user_db | Authentication, users, profiles and follow relationships |
| Post Service | 8082 | social_post_db | Posts, likes, comments and post visibility |
| Feed Service | 8083 | Redis | Personalized feed generation and retrieval |
| Notification Service | 8084 | social_notifications_db | Notification creation and management |

### User Service

Responsible for user identity and account-related functionality.

Main responsibilities:

- Registration and authentication.
- Password encryption and validation.
- Access-token generation.
- Refresh-token management.
- Profile management.
- Privacy settings.
- Follow and unfollow.
- Followers and following lists.
- Publishing user-related Kafka events.
- Internal user APIs for service-to-service communication.

### Post Service

Responsible for user-generated posts and social interactions.

Main responsibilities:

- Post creation and management.
- Post visibility.
- Likes and unlikes.
- Comment creation and retrieval.
- Post ownership validation.
- Idempotency handling.
- Optimistic locking.
- Transactional outbox processing.
- Publishing post and social activity events.
- Redis caching.

### Feed Service

Responsible for generating and retrieving personalized feeds.

Main responsibilities:

- Consume relevant Kafka events.
- Process follow and post-related activities.
- Maintain timeline-related Redis data.
- Retrieve post details using OpenFeign.
- Retrieve user information using OpenFeign.
- Return timeline responses.

### Notification Service

Responsible for storing and retrieving user notifications.

Main responsibilities:

- Consume social activity events.
- Generate notification records.
- Resolve actor information using User Service.
- Retrieve notifications.
- Retrieve unread notification counts.
- Mark notifications as read.
- Persist notification information in MySQL.

# 5. High-Level Data Flow

## 5.1 User Registration and Authentication Flow

```text
Client
  |
  v
API Gateway
  |
  v
User Service
  |
  v
Validate Registration Request
  |
  v
Check Email and Username
  |
  v
BCrypt Password Hashing
  |
  v
Save User and Profile
  |
  v
Return UserResponse
```

Login:

```text
Client
  |
  v
POST /api/auth/login
  |
  v
User Service
  |
  v
Validate Credentials
  |
  v
Generate JWT Access Token
  |
  v
Generate Opaque Refresh Token
  |
  v
Store Refresh Token in MySQL
  |
  v
Return Authentication Response
```

## 5.2 Follow and Unfollow Flow

```text
User A
  |
  | Follows
  v
User Service
  |
  v
Validate Current User and Target User
  |
  v
Create Follow Relationship
  |
  v
Persist Follow Record
  |
  v
Publish Follow Event
  |
  v
Apache Kafka
  |
  +--------------------------+
  |                          |
  v                          v
Feed Service           Notification Service
  |                          |
  v                          v
Update Feed State       Create Notification
```

## 5.3 Post Creation Flow

```text
Client
  |
  v
API Gateway
  |
  v
Post Service
  |
  v
Validate JWT Principal
  |
  v
Validate Post Request
  |
  v
Check Idempotency Key (if supplied)
  |
  v
Create Post
  |
  v
Save Post + Outbox Event
  |
  v
Database Transaction Commit
  |
  v
Outbox Relay
  |
  v
Apache Kafka
  |
  +---------------------------+
  |                           |
  v                           v
Feed Service             Notification Service
  |                           |
  v                           v
Process Feed Event       Process Applicable Event
```

## 5.4 Like and Comment Flow

```text
Client
  |
  v
Post Service
  |
  v
Validate Post and User
  |
  v
Save Like / Comment
  |
  v
Publish Social Activity Event
  |
  v
Apache Kafka
  |
  v
Notification Service
  |
  v
Create Notification
  |
  v
Persist in MySQL
```

## 5.5 Personalized Feed Flow

```text
User A requests Home Feed
  |
  v
API Gateway
  |
  v
Feed Service
  |
  v
Check Redis Timeline
  |
  +--------------------------+
  |                          |
  v                          v
Cache Hit                 Cache Miss
  |                          |
  v                          v
Return Cached          Retrieve Timeline
Feed                   Data from Redis
                             |
                             v
                       Retrieve Post Details
                       using OpenFeign
                             |
                             v
                       Enrich Feed Response
                             |
                             v
                       Return Feed
```

Feed processing is asynchronous. When relevant events are consumed, the feed service updates its timeline-related Redis structures.

# 6. Low-Level Design – LLD

This section describes how each microservice is organized internally and how requests move through the application layers.

## 6.1 Common Request Processing Flow

The business services generally follow a layered architecture.

```text
HTTP Request
     |
     v
Controller
     |
     v
Request DTO Validation
     |
     v
Service Interface
     |
     v
Service Implementation
     |
     +-------------------+
     |                   |
     v                   v
Repository          Feign Client
     |                   |
     v                   v
Database             Other Service
     |
     v
Entity to Response DTO
     |
     v
HTTP Response
```

### Controller Layer

- Exposes REST endpoints.
- Accepts request DTOs.
- Performs request validation.
- Calls service interfaces.
- Returns appropriate HTTP responses.

### Service Layer

- Contains business logic.
- Validates business rules.
- Coordinates repositories and external service calls.
- Manages transactions.
- Publishes or schedules events where required.

### Repository Layer

- Uses Spring Data JPA.
- Handles database persistence.
- Provides query methods.
- Performs database operations.

### DTO Layer

- Separates API request and response models from database entities.
- Provides input validation.
- Prevents exposing internal persistence models directly.

### Entity Layer

- Represents database tables.
- Defines entity relationships.
- Handles persistence-specific mappings.
- Includes auditing and optimistic-locking fields where required.

## 6.2 User Service LLD

Package structure:

```text
com.social.userservice
|
+-- config
|   +-- CacheConfig
|   +-- KafkaProducerConfig
|   +-- SecurityConfig
|
+-- controller
|   +-- AuthController
|   +-- UserController
|   +-- InternalUserController
|
+-- dto
|   +-- request
|   +-- response
|
+-- entity
|   +-- User
|   +-- UserProfile
|   +-- UserSettings
|   +-- Follow
|   +-- RefreshToken
|   +-- BaseAuditableEntity
|
+-- kafka
|   +-- UserEventPublisher
|
+-- mapper
|   +-- UserMapper
|
+-- outbox
|   +-- OutboxEvent
|   +-- OutboxRelay
|   +-- OutboxRepository
|
+-- repository
|   +-- UserRepository
|   +-- UserProfileRepository
|   +-- UserSettingsRepository
|   +-- FollowRepository
|   +-- RefreshTokenRepository
|
+-- service
|   +-- AuthService
|   +-- UserService
|   +-- ProfileVisibilityService
|   +-- PublicProfileCatalog
|
+-- service.impl
    +-- AuthServiceImpl
    +-- UserServiceImpl
```

Important implementation details:

- `AuthController` handles registration, login, refresh and logout.
- `UserController` exposes client-facing user APIs.
- `InternalUserController` exposes internal APIs used by other services.
- `AuthServiceImpl` handles authentication business logic.
- `UserServiceImpl` handles profile and follow-related operations.
- `UserMapper` converts entities into response DTOs.
- `RefreshTokenRepository` manages refresh-token persistence.
- `UserEventPublisher` and the outbox components support event publication.

**Internal API design:**

`InternalUserController` is intended for inter-service communication. These internal endpoints are not exposed through the public API Gateway routes.

They are protected through the service-level security configuration and the intended internal-service network boundary. A production deployment should additionally enforce service-to-service authentication and network isolation.

## 6.3 Post Service LLD

Package structure:

```text
com.social.postservice
|
+-- client
|   +-- UserServiceClient
|   +-- UserServiceFeign
|
+-- config
|   +-- CacheConfig
|   +-- KafkaProducerConfig
|   +-- SecurityConfig
|
+-- controller
|   +-- PostController
|   +-- CommentController
|
+-- dto
|   +-- request
|   +-- response
|
+-- entity
|   +-- Post
|   +-- Like
|   +-- Comment
|   +-- PostVisibility
|   +-- AuditableEntity
|
+-- idempotency
|   +-- IdempotencyService
|
+-- kafka
|   +-- PostEventPublisher
|
+-- outbox
|   +-- OutboxEvent
|   +-- OutboxRelay
|   +-- OutboxRepository
|
+-- repository
|   +-- PostRepository
|   +-- LikeRepository
|   +-- CommentRepository
|
+-- service
|   +-- PostService
|   +-- CommentService
|
+-- service.impl
    +-- PostServiceImpl
    +-- CommentServiceImpl
```

Important implementation details:

- `PostController` handles post-related APIs.
- `CommentController` handles comment operations.
- `PostServiceImpl` manages post business logic.
- `CommentServiceImpl` manages comment operations.
- `IdempotencyService` handles duplicate-request protection.
- `PostEventPublisher` handles event publication.
- `OutboxRelay` publishes committed outbox events to Kafka.
- `@Version` supports optimistic locking for concurrent updates.

## 6.4 Feed Service LLD

Package structure:

```text
com.social.feedservice
|
+-- client
|   +-- FeignConfig
|   +-- PostServiceFeign
|   +-- UserServiceClient
|   +-- UserServiceFeign
|
+-- config
|   +-- KafkaConsumerConfig
|   +-- SecurityConfig
|
+-- controller
|   +-- FeedController
|
+-- dto
|   +-- TimelinePostResponse
|
+-- kafka
|   +-- FeedKafkaListeners
|
+-- service
    +-- TimelineService
```

Important implementation details:

- `FeedController` exposes the home feed API.
- `TimelineService` implements timeline retrieval and feed processing.
- `FeedKafkaListeners` consumes relevant Kafka events.
- `PostServiceFeign` retrieves post details.
- `UserServiceFeign` retrieves user details.
- Redis stores timeline-related data for faster retrieval.

## 6.5 Notification Service LLD

Package structure:

```text
com.social.notificationservice
|
+-- client
|   +-- FeignConfig
|   +-- UserServiceFeign
|
+-- config
|   +-- KafkaConsumerConfig
|   +-- SecurityConfig
|
+-- controller
|   +-- NotificationController
|
+-- dto
|   +-- NotificationResponse
|
+-- entity
|   +-- Notification
|
+-- kafka
|   +-- NotificationKafkaListeners
|
+-- repository
|   +-- NotificationRepository
|
+-- service
|   +-- NotificationService
|
+-- service.impl
    +-- ActorNameResolver
    +-- NotificationServiceImpl
```

Important implementation details:

- `NotificationController` exposes notification APIs.
- `NotificationKafkaListeners` consumes social activity events.
- `NotificationServiceImpl` creates and manages notifications.
- `ActorNameResolver` resolves the actor's display information.
- `NotificationRepository` manages notification persistence.

## 6.6 Common Library LLD

The Common Library contains reusable cross-service functionality.

```text
com.social.common
|
+-- constants
|   +-- SocialConstants
|
+-- enums
|   +-- AccountVisibility
|   +-- NotificationType
|   +-- UserStatus
|
+-- events
|   +-- FollowEvent
|   +-- PostEvent
|   +-- SocialActionEvent
|   +-- UserEvent
|   +-- Topics
|
+-- exception
|   +-- ApiError
|   +-- BusinessException
|   +-- DuplicateResourceException
|   +-- ForbiddenException
|   +-- ResourceNotFoundException
|   +-- UnauthorizedException
|   +-- GlobalExceptionHandler
|
+-- jwt
|   +-- JwtProperties
|   +-- JwtService
|
+-- security
    +-- BearerTokenExtractor
    +-- CurrentUser
    +-- JwtAuthenticationFilter
    +-- UserPrincipal
```

The Common Library is intentionally kept focused on shared functionality rather than business-service implementations.

# 7. Project Structure

The repository is organized as follows:

```text
social-platform-application/
|
+-- .env
+-- .gitignore
+-- docker-compose.yml
+-- README.md
+-- Social Platform Application.json
+-- social-platform-sql.sql
|
+-- config-repo/
|   +-- application.yml
|   +-- api-gateway.yml
|   +-- user-service.yml
|   +-- post-service.yml
|   +-- feed-service.yml
|   +-- notification-service.yml
|
+-- docker/
|   |
|   +-- mysql/
|   |   +-- init/
|   |       +-- 01-databases.sql
|   |
|   +-- prometheus/
|   |   +-- prometheus.yml
|   |
|   +-- grafana/
|       +-- datasources/
|       |   +-- prometheus.yml
|       |
|       +-- dashboards/
|           +-- provider.yml
|
+-- microservices/
|   |
|   +-- pom.xml
|   |
|   +-- common-lib/
|   |   +-- pom.xml
|   |   +-- src/
|   |       +-- main/java/com/social/common/
|   |       +-- test/
|   |
|   +-- cloud/
|   |   +-- pom.xml
|   |   |
|   |   +-- api-gateway/
|   |   +-- config-server/
|   |   +-- service-registry/
|   |
|   +-- services/
|       +-- pom.xml
|       |
|       +-- user-service/
|       +-- post-service/
|       +-- feed-service/
|       +-- notification-service/
|
```

### Purpose of Important Directories

| Directory | Purpose |
|---|---|
| `microservices/` | Root Maven multi-module application |
| `common-lib/` | Shared security, JWT, events and exceptions |
| `cloud/` | Gateway, Config Server and Eureka |
| `services/` | Business microservices |
| `config-repo/` | Centralized application configuration |
| `docker/` | MySQL, Prometheus and Grafana configuration |
| `docker-compose.yml` | Complete infrastructure and application orchestration |
| `.env` | Environment-specific secrets and credentials |
| `Social Platform Application.json` | Postman API collection |
| `social-platform-sql.sql` | Database SQL reference |

# 8. Technology Stack

## 8.1 Backend Framework

| Technology | Version | Purpose |
|---|---|---|
| Java | 17 | Programming language |
| Spring Boot | 3.3.4 | Application framework |
| Spring Cloud | 2023.0.3 | Microservices infrastructure |
| Spring Security | Managed | Authentication and authorization |
| Spring Data JPA | Managed | Database persistence |
| Hibernate | Managed | ORM |
| Spring Kafka | Managed | Kafka integration |
| Spring Cloud OpenFeign | Managed | Synchronous inter-service communication |
| Spring Cloud Gateway | Managed | API routing and gateway filters |
| Spring Cloud Config | Managed | Centralized configuration |
| Spring Cloud Netflix Eureka | Managed | Service discovery |
| Spring Boot Actuator | Managed | Health checks and metrics |
| Spring Validation | Managed | Request validation |
| Springdoc OpenAPI | 2.5.0 | API documentation dependency |

## 8.2 Database and Caching

| Technology | Version | Purpose |
|---|---|---|
| MySQL | 8.4 | Relational database |
| Spring Data JPA | Managed | Repository abstraction |
| Flyway | Managed | Database schema migrations |
| Redis | 7.4 | Distributed caching |
| Hibernate | Managed | Entity persistence and ORM |

## 8.3 Messaging and Event Processing

| Technology | Version | Purpose |
|---|---|---|
| Apache Kafka | 4.2.0 | Event streaming |
| Spring Kafka | Managed | Kafka producer and consumer integration |
| Kafka KRaft | Built-in | Kafka metadata management without ZooKeeper |

## 8.4 Security

| Technology | Purpose |
|---|---|
| Spring Security | Application security |
| JJWT | JWT creation and validation |
| BCrypt | Password hashing |
| Opaque Refresh Tokens | Session renewal |
| Redis | Gateway rate limiting and caching |

JJWT version: `0.12.6`.

## 8.5 Build and Deployment

| Technology | Purpose |
|---|---|
| Maven | Multi-module build management |
| Google Jib | Docker image creation |
| Docker | Containerization |
| Docker Compose | Multi-container orchestration |
| Eclipse Temurin 17 JRE | Application container runtime |
| Lombok | Boilerplate reduction |

Jib version: `3.5.1`.

## 8.6 Monitoring

| Technology | Version | Purpose |
|---|---|---|
| Prometheus | 2.54.1 | Application metrics collection |
| Grafana | 11.2.0 | Monitoring dashboards |
| Spring Boot Actuator | Managed | Health and metrics endpoints |

# 9. Database Architecture

The application follows the database-per-service architectural principle.

Each persistence-owning business service manages its own database schema.

A shared MySQL server is used in the local Docker Compose environment, but the databases are logically separated.

| Service | Database |
|---|---|
| User Service | social_user_db |
| Post Service | social_post_db |
| Notification Service | social_notifications_db |
| Feed Service | Redis-based timeline storage |

Feed Service does not own a separate MySQL database in the current implementation.

## 9.1 User Database

Important entities:

- `users`
- `user_profiles`
- `user_settings`
- `follows`
- `refresh_tokens`
- `outbox_events`

Responsibilities:

- User identity.
- Profile information.
- Account privacy.
- Follow relationships.
- Refresh-token management.
- Outbox event persistence.

## 9.2 Post Database

Important entities:

- `posts`
- `likes`
- `comments`
- `outbox_events`

Responsibilities:

- Post information.
- Post visibility.
- Likes.
- Comments.
- Event publication.

## 9.3 Notification Database

Important entity:

- `notifications`

Responsibilities:

- Notification records.
- Actor and recipient information.
- Notification type.
- Read/unread state.
- Creation timestamps.

## 9.4 Database Migration Strategy

Flyway is used for database versioning and schema management.

Migration files are maintained inside each persistence-owning service:

```text
user-service/
  src/main/resources/db/migration/
    V1__init_user_schema.sql
    V2__add_outbox.sql
    V3__optimistic_locking.sql
    V4__account_visibility.sql

post-service/
  src/main/resources/db/migration/
    V1__init_post_schema.sql
    V2__add_outbox.sql
    V3__optimistic_locking.sql

notification-service/
  src/main/resources/db/migration/
    V1__init_notification_schema.sql
```

Flyway executes versioned migrations automatically when the application starts.

Hibernate schema generation is configured using:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
```

**Why Flyway?**

- Database schema changes are version-controlled.
- Migrations execute in a predictable order.
- Application deployments do not depend on Hibernate schema generation.
- Existing database structures are validated against JPA entities.

# 10. API Reference

All client-facing business APIs are accessed through the API Gateway.

Base URL:

```text
http://localhost:8080
```

The following table summarizes the main API groups and routes.

All protected endpoints require:

```http
Authorization: Bearer <access-token>
```

## 10.1 Authentication APIs

Base path: `/api/auth`

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| POST | `/api/auth/register` | Register a new user | No |
| POST | `/api/auth/login` | Authenticate user | No |
| POST | `/api/auth/refresh` | Refresh access token | No |
| POST | `/api/auth/logout` | Revoke refresh token | No |

Registration example:

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "email": "ramesh@example.com",
  "username": "ramesh",
  "password": "ramesh@123",
  "firstName": "Ramesh",
  "lastName": "J",
  "bio": "Java Backend Developer",
  "avatarUrl": "https://example.com/profile.jpg",
  "dateOfBirth": "1999-05-15",
  "visibility": "PUBLIC"
}
```

Registration returns a `UserResponse`. It does not automatically return access and refresh tokens in the current implementation.

Login example:

```http
POST /api/auth/login
```

```json
{
  "identifier": "ramesh",
  "password": "ramesh@123"
}
```

Login returns the authentication response containing the access token and refresh token.

## 10.2 User APIs

Base path: `/api/users`

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users/me` | Retrieve authenticated user |
| GET | `/api/users/{username}` | Retrieve user profile |
| PUT | `/api/users/me` | Update current user profile |
| PUT | `/api/users/me/privacy` | Update privacy settings |
| POST | `/api/users/{userId}/follow` | Follow a user |
| DELETE | `/api/users/{userId}/follow` | Unfollow a user |
| GET | `/api/users/{userId}/followers` | Retrieve followers |
| GET | `/api/users/{userId}/following` | Retrieve following users |

Example – Update profile:

```http
PUT /api/users/me
```

```json
{
  "firstName": "Ramesh",
  "lastName": "J",
  "bio": "Java Backend Developer",
  "avatarUrl": "https://example.com/profile.jpg",
  "dateOfBirth": "1999-05-15"
}
```

Example – Follow a user:

```http
POST /api/users/{userId}/follow
```

Example – Retrieve followers:

```http
GET /api/users/{userId}/followers?page=0&size=20
```

## 10.3 Post APIs

Base path: `/api/posts`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/posts` | Create a post |
| GET | `/api/posts/{postId}` | Retrieve a post |
| GET | `/api/posts/author/{userId}` | Retrieve posts by author |
| GET | `/api/posts/timeline` | Retrieve public posts timeline |
| PUT | `/api/posts/{postId}` | Update a post |
| DELETE | `/api/posts/{postId}` | Delete a post |

Example – Create post:

```http
POST /api/posts
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{
  "content": "My first post on the Social Platform",
  "visibility": "PUBLIC"
}
```

The `Idempotency-Key` header can be supplied for post creation to protect against duplicate submissions.

Example:

```http
Idempotency-Key: unique-request-identifier
```

The header is optional in the current implementation.

## 10.4 Like APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/posts/{postId}/like` | Like a post |
| DELETE | `/api/posts/{postId}/like` | Unlike a post |

## 10.5 Comment APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/posts/{postId}/comments` | Create a comment |
| GET | `/api/posts/{postId}/comments` | Retrieve comments |

Example:

```http
POST /api/posts/{postId}/comments
```

```json
{
  "content": "Great post!"
}
```

Retrieve comments:

```http
GET /api/posts/{postId}/comments?page=0&size=20
```

## 10.6 Feed APIs

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/feed` | Retrieve personalized home feed |

Example:

```http
GET /api/feed?limit=50
```

## 10.7 Notification APIs

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/notifications` | Retrieve notifications |
| GET | `/api/notifications/unread-count` | Retrieve unread notification count |
| POST | `/api/notifications/read` | Mark notifications as read |

Example:

```http
GET /api/notifications?page=0&size=20
```

The API reference above describes the public API surface represented in the project and its Postman collection. Internal service-to-service endpoints are intentionally excluded from the public API list.

# 11. Authentication and Security

The application uses JWT-based authentication with Spring Security.

## 11.1 Authentication Architecture

The User Service is responsible for authentication and token management.

The API Gateway validates JWT tokens before routing protected requests.

The shared Common Library provides reusable JWT and security utilities.

## 11.2 JWT Authentication Flow

```text
Client
  |
  v
POST /api/auth/login
  |
  v
User Service
  |
  v
Validate Username / Email and Password
  |
  v
Generate Access Token
  |
  v
Generate Refresh Token
  |
  v
Store Refresh Token in MySQL
  |
  v
Return Authentication Response
  |
  v
Client Stores Tokens
  |
  v
Client Sends Authorization Header
  |
  v
API Gateway
  |
  v
JwtValidationGatewayFilter
  |
  v
Validate Signature and Expiration
  |
  v
Forward Request to Business Service
```

## 11.3 Access Token and Refresh Token

| Token | Purpose |
|---|---|
| Access Token | Authorizes API requests |
| Refresh Token | Obtains a new access token |

The access token is a signed JWT.

The refresh token is opaque and persisted in MySQL.

The application supports refresh-token rotation. When a valid refresh token is used, the existing token is rotated and a new authentication response is returned.

## 11.4 Security Components

| Component | Responsibility |
|---|---|
| JwtService | JWT generation and validation |
| JwtAuthenticationFilter | JWT authentication for service security |
| JwtValidationGatewayFilter | Gateway-level JWT validation |
| UserPrincipal | Represents authenticated user information |
| CurrentUser | Provides access to the current authenticated user |
| BearerTokenExtractor | Extracts Bearer tokens |
| SecurityConfig | Configures service-level security |

Each business service maintains its own Spring Security configuration because each independently deployable service is a separate security boundary.

The Gateway provides centralized JWT validation, while business services retain their own security configuration and authorization checks.

## 11.5 Password Security

Passwords are hashed using BCrypt.

Plain-text passwords are never stored in the database.

# 12. Kafka – Event-Driven Architecture

Apache Kafka is used for asynchronous communication between business services.

Kafka runs in KRaft mode without ZooKeeper.

## 12.1 Kafka Topics

The shared topic definitions include:

| Topic | Purpose |
|---|---|
| `users.events` | User-related events |
| `posts.events` | Post-related events |
| `social.actions` | Social interaction events |

The Kafka configuration uses three partitions and a replication factor of one in the local development environment.

## 12.2 Kafka Producers and Consumers

| Service | Role | Responsibility |
|---|---|---|
| User Service | Producer | Publishes user and follow-related events |
| Post Service | Producer | Publishes post and social activity events |
| Feed Service | Consumer | Processes relevant feed-related events |
| Notification Service | Consumer | Processes relevant notification events |

The consumer groups are configured independently so that Feed and Notification processing can happen separately.

## 12.3 Event Processing

The application uses shared event models in Common Library:

- `UserEvent`
- `FollowEvent`
- `PostEvent`
- `SocialActionEvent`

The shared `Topics` class centralizes Kafka topic definitions.

## 12.4 Transactional Outbox Pattern

User Service and Post Service implement the transactional outbox pattern.

The problem with direct Kafka publishing is that database persistence and event publishing are two separate operations.

For example:

1. A post is saved in MySQL.
2. The application attempts to publish a Kafka event.
3. Kafka publication fails.

The database operation may succeed even though downstream services never receive the event.

The transactional outbox pattern addresses this consistency problem.

```text
Business Operation
       |
       v
Database Transaction
       |
       +--------------------+
       |                    |
       v                    v
   Save Entity         Save Outbox Event
       |                    |
       +--------------------+
                |
                v
          Transaction Commit
                |
                v
           Outbox Relay
                |
                v
          Apache Kafka
                |
                v
        Consumer Services
```

The business entity and outbox event are saved in the same database transaction.

An outbox relay subsequently publishes pending events to Kafka.

This improves reliability between database persistence and event publication.

# 13. Redis – Caching Strategy

Redis is used as a distributed caching layer.

It reduces repeated database and service calls for frequently accessed data.

## 13.1 Cache Usage

| Service | Cache Responsibility |
|---|---|
| User Service | Public profile caching |
| Post Service | Post-related caching |
| Feed Service | Timeline and feed-related storage |
| API Gateway | Rate-limiting support |

## 13.2 Cache Keys

Examples of the Redis key structures:

| Cache Key | Purpose |
|---|---|
| `publicProfiles` | Public profile caching |
| `postById` | Post retrieval caching |
| `feed:timeline:` | User timeline lists |
| `feed:post:` | Feed post data |
| Idempotency-related keys | Duplicate request protection |

## 13.3 Cache Expiration

The implementation uses different TTL values depending on the cached information.

Examples:

- Public profiles: 15 minutes.
- Default cache TTL: 10 minutes.
- Anonymous post retrieval cache: 10 minutes.
- Idempotency lock: 30 seconds.
- Idempotency response retention: 24 hours.

These values are implementation-specific cache policies, not universal Redis defaults.

## 13.4 API Gateway Rate Limiting

The Gateway uses Redis-backed request rate limiting.

Configured parameters include:

- Replenish rate: 20 requests per second.
- Burst capacity: 40 requests.

This helps protect downstream services from excessive incoming traffic.

# 14. Design Patterns and Implementation Concepts

The application demonstrates several commonly used enterprise backend architecture patterns.

| Pattern / Concept | Where Used | Purpose |
|---|---|---|
| Microservices Architecture | Entire application | Independent business services |
| API Gateway | API Gateway | Centralized API entry point |
| Service Discovery | Eureka | Dynamic service discovery |
| Centralized Configuration | Config Server | External configuration |
| Database per Service | User, Post, Notification | Data ownership and isolation |
| Layered Architecture | Business services | Separation of concerns |
| DTO Pattern | Controllers and services | API/persistence separation |
| Repository Pattern | Spring Data JPA | Data access abstraction |
| Service Layer Pattern | Business services | Business logic separation |
| Dependency Injection | Spring | Loose coupling |
| Event-Driven Architecture | Kafka | Asynchronous communication |
| Publisher/Subscriber | Kafka | Independent event processing |
| Transactional Outbox | User and Post Services | Reliable event publication |
| Idempotency | Post Service | Duplicate request protection |
| Optimistic Locking | User and Post entities | Concurrent update protection |
| Cache-Aside | Redis caching | Reduce repeated data access |
| Token-Based Authentication | JWT | Stateless API authentication |
| Centralized Exception Handling | Common Library | Consistent API errors |
| Database Migration | Flyway | Version-controlled schema changes |
| Health Monitoring | Actuator | Application health checks |

## 14.1 Optimistic Locking

Optimistic locking is used to handle concurrent updates.

Entities use JPA's `@Version` field.

When two transactions attempt to update the same record, the version is checked to prevent silent overwrites.

## 14.2 Idempotency

Idempotency is implemented for post creation.

It helps prevent duplicate post creation when clients retry requests because of network issues or uncertain responses.

## 14.3 Auditing

The application uses auditable base entities to track creation and modification information.

Examples include:

- Created timestamp.
- Updated timestamp.

## 14.4 Exception Handling

Shared exception classes are maintained in Common Library.

Examples:

- `BusinessException`
- `DuplicateResourceException`
- `ForbiddenException`
- `ResourceNotFoundException`
- `UnauthorizedException`

`GlobalExceptionHandler` provides centralized API error handling.

# 15. Infrastructure and Monitoring

## 15.1 MySQL

MySQL is the primary relational database.

Docker Compose starts one MySQL instance with separate schemas for the persistence-owning services.

The database container exposes port `3307` on the host.

## 15.2 Redis

Redis is used for distributed caching and Gateway rate limiting.

Redis uses persistent storage through Docker volumes and an LRU eviction policy.

## 15.3 Apache Kafka

Kafka runs using KRaft mode.

There is no ZooKeeper dependency.

Docker Compose configures separate advertised listeners for host-based and container-based communication:

- Host applications: `localhost:9092`
- Container applications: `kafka:19092`

## 15.4 Prometheus

Prometheus collects application metrics through Spring Boot Actuator endpoints.

The Prometheus configuration is maintained at:

```text
docker/prometheus/prometheus.yml
```

Metrics are exposed through the application's Prometheus actuator endpoint.

## 15.5 Grafana

Grafana is used to visualize application metrics.

Configuration is maintained under:

```text
docker/grafana/
    datasources/
    dashboards/
```

Prometheus is provisioned as the Grafana data source.

# 16. Running the Application Locally

This approach is recommended for development and debugging using IntelliJ IDEA.

## 16.1 Prerequisites

Install the following:

| Software | Requirement |
|---|---|
| JDK | Java 17 |
| Maven | 3.9+ recommended |
| IntelliJ IDEA | Any edition supporting Spring Boot development |
| MySQL | 8.x |
| Redis | 7.x |
| Apache Kafka | 4.x |
| Git | Latest stable version |
| Postman | API testing |
| Docker Desktop | For infrastructure containers |

Docker can be used to start MySQL, Redis and Kafka without installing each infrastructure component separately.

## 16.2 Clone the Repository

```bash
git clone https://github.com/Ramesh-Jakkula/ramesh-projects.git
```

Navigate to the project directory:

```bash
cd ramesh-projects/social-platform-application
```

## 16.3 Configure Environment Variables

Create or update the `.env` file in the project root.

```env
JWT_SECRET=your_secure_jwt_secret_at_least_256_bits
MYSQL_ROOT_PASSWORD=your_mysql_password

GRAFANA_USER=admin
GRAFANA_PASSWORD=your_grafana_password
```

Use secure values for actual environments.

Never commit production credentials or real secrets to Git.

For local IntelliJ execution, ensure the same required environment variables are available to the running Spring Boot configurations.

## 16.4 Start Infrastructure

Start the following infrastructure components:

1. MySQL.
2. Redis.
3. Apache Kafka.

For example, using Docker containers:

```bash
docker compose up -d mysql redis kafka
```

Check running containers:

```bash
docker ps
```

Verify the services are healthy before starting the business applications.

Make sure the three MySQL databases have been created.

## 16.5 Build the Maven Project

Navigate to the Maven project:

```bash
cd microservices
```

Build all modules:

```bash
mvn clean install -DskipTests
```

This builds:

- Common Library.
- Cloud infrastructure modules.
- Business microservices.

## 16.6 Configure Startup Order

Start the services in the following order.

**Step 1 – Service Registry**

Start:

```text
service-registry
```

Port:

```text
8761
```

**Step 2 – Config Server**

Start:

```text
config-server
```

Port:

```text
8888
```

**Step 3 – Business Services**

Start the following applications:

1. User Service.
2. Post Service.
3. Feed Service.
4. Notification Service.

**Step 4 – API Gateway**

Start:

```text
api-gateway
```

Port:

```text
8080
```

## 16.7 Local Application Startup Summary

| Order | Application | Port |
|---:|---|---:|
| 1 | Service Registry | 8761 |
| 2 | Config Server | 8888 |
| 3 | User Service | 8081 |
| 4 | Post Service | 8082 |
| 5 | Feed Service | 8083 |
| 6 | Notification Service | 8084 |
| 7 | API Gateway | 8080 |

## 16.8 Verify the Application

Check Eureka:

```text
http://localhost:8761
```

Check the API Gateway:

```text
http://localhost:8080/actuator/health
```

Check the Config Server:

```text
http://localhost:8888/actuator/health
```

Once the services are started and registered, use Postman to test the APIs.

# 17. Running with Docker Compose

The project supports complete containerized execution using Docker Compose.

All application services and required infrastructure are orchestrated through the root `docker-compose.yml`.

## 17.1 Docker Compose Services

The Compose configuration includes:

| Container | Image | Host Port |
|---|---|---:|
| social-mysql | mysql:8.4 | 3307 |
| social-redis | redis:7.4-alpine | 6379 |
| social-kafka | apache/kafka:4.2.0 | 9092 |
| social-config-server | <DOCKERHUB_USERNAME>/config-server:1.0.0 | 8888 |
| social-service-registry | <DOCKERHUB_USERNAME>/service-registry:1.0.0 | 8761 |
| social-api-gateway | <DOCKERHUB_USERNAME>/api-gateway:1.0.0 | 8080 |
| social-user-service | <DOCKERHUB_USERNAME>/user-service:1.0.0 | 8081 |
| social-post-service | <DOCKERHUB_USERNAME>/post-service:1.0.0 | 8082 |
| social-feed-service | <DOCKERHUB_USERNAME>/feed-service:1.0.0 | 8083 |
| social-notification-service | <DOCKERHUB_USERNAME>/notification-service:1.0.0 | 8084 |
| social-prometheus | prom/prometheus:v2.54.1 | 9090 |
| social-grafana | grafana/grafana:11.2.0 | 3000 |

## 17.2 Build Docker Images Using Jib

The project uses Google Jib to create Docker images without maintaining individual Dockerfiles.

Navigate to:

```bash
cd microservices
```

Build all application images:

```bash
mvn -DskipTests compile jib:dockerBuild
```

This builds the configured application images locally.

The image naming convention is:

```text
<DOCKERHUB_USERNAME>/<service-name>:1.0.0
```

For example:

```text
<DOCKERHUB_USERNAME>/user-service:1.0.0
<DOCKERHUB_USERNAME>/post-service:1.0.0
<DOCKERHUB_USERNAME>/feed-service:1.0.0
<DOCKERHUB_USERNAME>/notification-service:1.0.0
```

The Jib configuration uses:

```text
Base image: eclipse-temurin:17-jre
Containerizing mode: packaged
Jib version: 3.5.1
```

## 17.3 Start the Complete Application

Navigate to the project root:

```bash
cd social-platform-application
```

Ensure `.env` is configured.

Start all services:

```bash
docker compose up -d
```

Docker Compose starts the infrastructure and application containers using the configured dependencies and health checks.

## 17.4 Verify Running Containers

```bash
docker compose ps
```

View application logs:

```bash
docker compose logs -f
```

View individual service logs:

```bash
docker logs -f social-user-service
docker logs -f social-post-service
docker logs -f social-feed-service
docker logs -f social-notification-service
docker logs -f social-api-gateway
```

## 17.5 Stop the Application

```bash
docker compose down
```

To remove containers and persistent volumes:

```bash
docker compose down -v
```

**Warning:** The `-v` option deletes persistent database, Redis and monitoring volumes. Use it only when you intentionally want to reset local data.

### 17.6 Monitoring Only – Local Application Execution

To run the application locally with monitoring:

1. Start Kafka and Redis locally.
2. Uncomment/enable the local Spring Boot service targets in `docker/prometheus/prometheus.yml`.
3. Run Eureka, Config Server, User, Post, Feed, Notification, and API Gateway services from IntelliJ.
4. Start only Prometheus and Grafana using Docker Compose:

   ```bash
   docker compose up -d --no-deps prometheus grafana
```
This is useful for local development and without running the complete application stack inside Docker.

# 18. Testing with Postman

The repository includes a Postman collection:

```text
Social Platform Application.json
```

Import the collection into Postman.

Base URL:

```text
http://localhost:8080
```

The collection uses variables to manage:

- Base URL.
- Access token.
- Refresh token.
- User IDs.
- Post ID.

The registration and authentication requests can be used to obtain the required test identities and tokens. Update collection scripts or variables if the collection's token extraction behavior differs from the current registration response.

## 18.1 Recommended Testing Sequence

Execute the requests in the following order.

| Order | Test | Purpose |
|---:|---|---|
| 1 | Infrastructure Checks | Verify Gateway, Config Server and Eureka |
| 2 | Authentication | Register, login, refresh and logout |
| 3 | User Profile | Retrieve and update profiles |
| 4 | Privacy Settings | Test account visibility |
| 5 | Follow System | Follow users and retrieve relationships |
| 6 | Posts | Create, retrieve, update and delete posts |
| 7 | Likes and Comments | Test social interactions |
| 8 | Feed | Retrieve personalized timeline |
| 9 | Notifications | Retrieve and mark notifications as read |
| 10 | Negative Tests | Test unauthorized access and validation |

## 18.2 Two-User Testing Scenario

For realistic testing, create two users.

```text
User A
  |
  | Follows
  v
User B
  |
  | Creates Post
  v
Post Service
  |
  v
Kafka Event
  |
  v
Feed Service
  |
  v
User A sees User B's post
```

Additional scenario:

```text
User A likes User B's post
  |
  v
Post Service
  |
  v
Kafka
  |
  v
Notification Service
  |
  v
User B receives notification
```

## 18.3 Important API Testing Notes

- Register two different users.
- Authenticate both users separately.
- Use the correct access token for each user.
- Follow User B from User A.
- Create a post using User B.
- Retrieve the feed using User A.
- Like and comment on User B's post using User A.
- Retrieve notifications using the recipient's access token.
- Allow a short delay for Kafka event processing before checking feed and notifications.

The feed and notification workflows are asynchronous, so the result may not be available immediately after the original API request.

# 19. Monitoring and Health Checks

## 19.1 Application Health

API Gateway:

```text
http://localhost:8080/actuator/health
```

User Service:

```text
http://localhost:8081/actuator/health
```

Post Service:

```text
http://localhost:8082/actuator/health
```

Feed Service:

```text
http://localhost:8083/actuator/health
```

Notification Service:

```text
http://localhost:8084/actuator/health
```

## 19.2 Prometheus

URL:

```text
http://localhost:9090
```

Prometheus collects application metrics from the configured actuator endpoints.

## 19.3 Grafana

URL:

```text
http://localhost:3000
```

Default local credentials, if unchanged:

```text
Username: admin
Password: admin
```

For actual deployment, configure secure credentials through environment variables.

Grafana uses Prometheus as its provisioned data source.

# 20. Configuration and Environment Variables

Application configuration is maintained separately from application code.

The project contains:

```text
config-repo/
    application.yml
    api-gateway.yml
    user-service.yml
    post-service.yml
    feed-service.yml
    notification-service.yml
```

The shared `application.yml` contains common configuration such as:

- JWT properties.
- Access-token expiration.
- JPA configuration.
- Hibernate time zone.
- Actuator endpoint exposure.
- Prometheus metrics tags.
- Eureka registration settings.

Service-specific YAML files contain the configuration relevant to individual microservices.

## 20.1 Important Environment Variables

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | JWT signing secret |
| `MYSQL_ROOT_PASSWORD` | MySQL root password |
| `DB_HOST` | MySQL hostname |
| `DB_PORT` | MySQL port |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `REDIS_HOST` | Redis hostname |
| `REDIS_PORT` | Redis port |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka bootstrap address |
| `CONFIG_SERVER_URL` | Config Server address |
| `EUREKA_URL` | Eureka server address |
| `GRAFANA_USER` | Grafana administrator username |
| `GRAFANA_PASSWORD` | Grafana administrator password |

## 20.2 Local and Docker Networking

When applications run directly on the host:

```text
MySQL: localhost:3307
Redis: localhost:6379
Kafka: localhost:9092
Eureka: localhost:8761
Config Server: localhost:8888
```

When applications run inside Docker Compose:

```text
MySQL: mysql:3306
Redis: redis:6379
Kafka: kafka:19092
Eureka: service-registry:8761
Config Server: config-server:8888
```

This distinction is important because `localhost` inside a container refers to that container itself, not another Docker service.

# 21. Known Limitations and Future Improvements

The current implementation focuses on core social networking backend functionality.

The following areas can be considered for future enhancements.

| Area | Current Scope / Future Improvement |
|---|---|
| Frontend | Backend APIs only; frontend integration can be added |
| Media Upload | Image/video upload and object storage are not implemented |
| Notifications | In-app notification persistence and retrieval are implemented; email and SMS delivery are not included |
| Kafka Reliability | Further improvements to retries, dead-letter topics and consumer recovery |
| Service Security | Stronger internal service authentication and network isolation |
| Feed Scalability | More advanced feed ranking and large-scale fan-out strategies |
| Search | User and post search functionality |
| Social Features | Additional interactions and content-sharing capabilities |
| Testing | Expand integration and end-to-end test coverage |
| Observability | Distributed tracing and centralized log aggregation |
| Deployment | Kubernetes-based orchestration and production deployment configuration |

---

# Conclusion

The Social Platform project demonstrates the implementation of a distributed backend application using Spring Boot microservices.

It brings together several enterprise backend development concepts:

- Microservices architecture.
- API Gateway and service discovery.
- Centralized configuration.
- JWT authentication and Spring Security.
- Database-per-service architecture.
- Spring Data JPA and Flyway.
- Apache Kafka and event-driven communication.
- Transactional outbox pattern.
- Redis caching and rate limiting.
- Idempotency and optimistic locking.
- Docker and Docker Compose.
- Prometheus and Grafana monitoring.

The application has been tested through local execution using IntelliJ IDEA and through the complete Docker Compose environment.

**Postman Collection:** `Social Platform Application.json`

**API Gateway:** http://localhost:8080

**Eureka Dashboard:** http://localhost:8761

**Prometheus:** http://localhost:9090

**Grafana:** http://localhost:3000
