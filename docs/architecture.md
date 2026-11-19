# BrewOps AI – System Architecture

## 1. Introduction

BrewOps AI follows a modular monolithic backend architecture with a separate AI service.

The application consists of two user-facing portals, a central backend, a relational database and an independent AI service.

The architecture is designed to support multiple coffeehouse branches, customer ordering, inventory management, business analytics and AI-powered operations.

## 2. Architecture Overview

The application contains the following major components:

1. Customer Portal
2. Enterprise Portal
3. Spring Boot Backend
4. PostgreSQL Database
5. Python FastAPI AI Service
6. Redis Cache
7. WebSocket Notification Service

## 3. Frontend Architecture

### 3.1 Customer Portal

Technology: React + TypeScript

Responsibilities:

- Customer registration and login.
- Product browsing.
- Menu and product details.
- Branch selection.
- Shopping cart.
- Order placement.
- Payment simulation.
- Order tracking.
- Order history.
- Rewards and feedback.
- Product recommendations.

### 3.2 Enterprise Portal

Technology: React + TypeScript

Responsibilities:

- Super Admin dashboard.
- Branch Manager dashboard.
- Staff dashboard.
- Business Analyst dashboard.
- User and branch management.
- Product and inventory management.
- Order monitoring.
- Business analytics.
- AI Operations Copilot.

Both portals will initially be maintained in one frontend codebase with separate layouts, routes and role-based access.

## 4. Backend Architecture

Technology: Java + Spring Boot

The backend follows a layered architecture.

### 4.1 Controller Layer

Responsibilities:

- Receive HTTP requests.
- Validate request inputs.
- Return HTTP responses.
- Connect API endpoints to service methods.

### 4.2 Service Layer

Responsibilities:

- Implement business logic.
- Process orders.
- Calculate inventory consumption.
- Manage stock transfers.
- Generate analytics.
- Coordinate transactions.

### 4.3 Repository Layer

Technology: Spring Data JPA

Responsibilities:

- Communicate with PostgreSQL.
- Perform database operations.
- Retrieve and update records.
- Execute database queries.

### 4.4 Security Layer

Technology: Spring Security + JWT

Responsibilities:

- Authenticate users.
- Authorise user roles.
- Protect REST API endpoints.
- Enforce branch-level data access.
- Secure application resources.

## 5. Database Architecture

Technology: PostgreSQL

PostgreSQL stores the application's permanent business data.

Major data categories:

- Users and roles.
- Branch information.
- Products and ingredients.
- Product recipes.
- Customer orders.
- Order items and payments.
- Inventory and stock movements.
- Customer rewards.
- Business analytics.
- AI forecasts and alerts.

The database uses primary keys, foreign keys, constraints and transactions to maintain data integrity.

## 6. AI Service Architecture

Technology: Python + FastAPI

The AI service operates independently from the Spring Boot backend.

### 6.1 Demand Forecasting

- Analyse historical sales.
- Predict future product demand.
- Estimate ingredient requirements.
- Recommend inventory replenishment.

### 6.2 Anomaly Detection

- Detect unusual sales patterns.
- Identify inventory discrepancies.
- Flag unexpected business activity.

### 6.3 AI Operations Copilot

- Accept natural-language business questions.
- Retrieve relevant business information through authorised backend APIs.
- Generate business summaries.
- Explain operational trends.
- Provide data-driven recommendations.

The AI service must respect user permissions and must not access unauthorised branch data.

## 7. Caching Architecture

Technology: Redis

Redis is used for:

- Frequently accessed product information.
- Menu caching.
- Selected dashboard summaries.
- Temporary application data.

Frequently changing inventory and order information must not be served from stale cache data.

## 8. Real-Time Communication

Technology: WebSockets

WebSockets support real-time communication between the backend and frontend.

Examples:

- New order notifications.
- Order preparation updates.
- Low-stock alerts.
- Inventory notifications.
- Branch operational alerts.

## 9. Request Processing Flow

Example: Customer places a Cappuccino order.

1. Customer selects a product in the React application.
2. React sends an HTTP request to the Spring Boot backend.
3. Spring Security authenticates the customer.
4. Spring Boot validates the product, branch, order and availability.
5. The order service processes the business transaction.
6. PostgreSQL stores the order and related records.
7. The inventory service updates ingredient consumption according to product recipes at the appropriate preparation stage.
8. The WebSocket service notifies branch staff.
9. Staff receives the order in the enterprise dashboard.
10. Customer receives order status updates.

## 10. High-Level Architecture Diagram

```text
CUSTOMER PORTAL                ENTERPRISE PORTAL
React + TypeScript             React + TypeScript
       |                              |
       +---------------+--------------+
                       |
                       v
              SPRING BOOT BACKEND
                       |
              SPRING SECURITY + JWT
                       |
              BUSINESS LOGIC LAYER
                       |
         +-------------+-------------+
         |             |             |
         v             v             v
     PostgreSQL      Redis       WebSockets
         |
         |             |
         |       Real-Time Updates
         |
         v
    BUSINESS DATA

              SPRING BOOT BACKEND
                       |
                       v
               PYTHON FASTAPI
                  AI SERVICE
                       |
             +---------+---------+
             |         |         |
             v         v         v
          Demand   Anomaly     AI
        Forecasting Detection Copilot
```

## 11. Deployment Architecture

The application will use Docker for containerisation.

Planned containers:

- Frontend application.
- Spring Boot backend.
- PostgreSQL database.
- Python FastAPI AI service.
- Redis.

GitHub Actions will be used for automated build and testing workflows.

Cloud deployment will be implemented during the final development phase.

## 12. Architecture Design Principles

- Separation of concerns.
- Modular backend development.
- Secure API communication.
- Role-based access control.
- Branch-level data isolation.
- Database transaction management.
- Independent AI service.
- Reusable frontend components.
- Maintainable and testable code.

## 13. Future Enhancements

- Microservices migration where justified.
- Event-driven architecture.
- Advanced monitoring and observability.
- Cloud infrastructure scaling.
- External payment gateway integration.
- Advanced AI recommendation models.

## 14. Conclusion

BrewOps AI uses a modular full-stack architecture combining React, Spring Boot, PostgreSQL and Python-based AI services.

The architecture provides a foundation for building a secure, maintainable and scalable multi-branch coffeehouse operations platform.