# BrewOps AI
### AI-Powered Enterprise Multi-Store Coffeehouse Operations & Intelligence Platform

BrewOps AI is an enterprise-style coffeehouse operations and intelligence platform designed to manage multiple store branches through a unified system.

It combines full-stack development, business intelligence, inventory management, real-time monitoring, and AI-powered decision support to help coffeehouse businesses improve operational efficiency.

This is an independent portfolio project and is not affiliated with or an official product of Starbucks.

## Project Objectives

- Manage multiple coffeehouse branches from one platform.
- Streamline customer orders and store operations.
- Monitor inventory levels and stock movements.
- Analyse sales and business performance.
- Forecast product demand using machine learning.
- Detect unusual operational patterns.
- Provide an AI-powered Operations Copilot for business insights.

## User Roles

| Role | Responsibilities |
|---|---|
| Super Admin | Manages all branches, users, products and company-wide analytics |
| Branch Manager | Manages assigned branch operations, staff and inventory |
| Staff / Barista | Handles orders and permitted store operations |
| Business Analyst | Views reports, forecasts and business analytics |
| Customer | Browses products, places orders and tracks purchases |

## Main Modules

1. Authentication and Role-Based Access Control
2. Multi-Store Management
3. Product and Recipe Management
4. Order Management
5. Inventory Management
6. Business Intelligence Dashboard
7. AI Demand Forecasting
8. AI Operations Copilot

Additional capabilities include anomaly detection, inventory optimisation and real-time notifications.

## Technology Stack

**Frontend**
- React
- TypeScript
- Tailwind CSS
- shadcn/ui
- Recharts
- Vite
- Lucide React

**Backend**
- Java 21
- Spring Boot 4.0.9
- Spring Security
- JWT Authentication
- Spring Data JPA
- Hibernate ORM
- Flyway Database Migration

**Database**
- PostgreSQL 18
- Flyway Versioned SQL Migrations

**AI Service**
- Python
- FastAPI
- NumPy
- Pandas
- Scikit-learn
- Machine Learning Models

**Infrastructure and Tools**
- Redis (planned)
- WebSockets
- Docker
- Docker Compose
- Git and GitHub
- Postman
- GitHub Actions

## System Architecture

The platform contains two frontend portals connected to a shared backend.

- Customer Portal – customer-facing ordering and account features.
- Enterprise Portal – operational tools for administrators, managers, staff and analysts.

Both portals communicate with the Spring Boot REST API. The backend manages authentication, authorization, business logic and database operations.

The Python FastAPI service handles machine-learning predictions and AI-powered insights. The backend controls access to business data before providing information to the AI service.

## Project Structure

```text
brewops-ai/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   │       └── db/
│   │   │           └── migration/
│   │   │               └── V1__baseline_schema.sql
│   │   └── test/
│   └── pom.xml
│
├── frontend/
├── ai-service/
│
├── docs/
│   ├── requirements.md
│   ├── architecture.md
│   └── database-design.md
│
├── .gitignore
├── docker-compose.yml
└── README.md
```

## Database Migration Management

BrewOps AI uses Flyway to manage PostgreSQL schema changes.

Hibernate is configured with:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

This ensures Hibernate validates the database schema instead of automatically modifying it.

Flyway configuration:

```properties
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=false
spring.flyway.baseline-version=1
```

### Migration Naming Convention

Future migrations must follow Flyway's versioned migration naming convention:

```text
V2__description.sql
V3__description.sql
V4__description.sql
```

Migration files are stored under:

```text
backend/src/main/resources/db/migration/
```

### Fresh Database Setup

1. Create an empty PostgreSQL database.
2. Configure database connection environment variables.
3. Start the Spring Boot backend.

Flyway automatically discovers and executes pending migrations.

### Existing Database Setup

For an existing database whose schema matches the baseline migration:

1. Take a database backup.
2. Verify the existing schema against the baseline.
3. Run Flyway baseline at version 1.
4. Start the backend.
5. Verify Flyway validation and Hibernate schema validation.

The existing BrewOps development database has been baselined at version 1.

### Creating Future Migrations

When the database schema changes:

1. Create a new versioned SQL migration.
2. Include the required schema changes.
3. Test the migration against a separate database.
4. Validate the migration.
5. Commit the migration file with the corresponding application changes.

Do not edit an already-applied migration. Create a new version instead.

Never use Flyway clean against databases containing important application data.

## Development Roadmap

- [x] Phase 1 – Planning and System Design
- [x] Phase 2 – Core Backend Foundation
- [x] Phase 3 – Frontend Foundation
- [x] Phase 4 – Core Business Modules
- [x] Phase 5 – Initial AI Integration
- [ ] Phase 6 – Advanced Engineering and Testing
- [ ] Phase 7 – Deployment and Documentation

## Current Development Status

The project has progressed beyond initial planning and system design.

Implemented and verified foundations include:

- Multi-role backend architecture.
- Spring Security and JWT authentication foundation.
- PostgreSQL database integration.
- Product, recipe, order and inventory modules.
- AI sales forecasting.
- Product demand forecasting.
- Sales anomaly detection.
- AI inventory optimisation.
- React and TypeScript frontend foundation.
- Enterprise dashboards and analytics visualisations.
- Python FastAPI AI microservice.
- Flyway database migration integration.
- Hibernate schema validation.

The initial Flyway V1 migration was tested successfully against a separate empty PostgreSQL database.

The existing development database was baselined at version 1, and Spring Boot successfully started with Flyway validation and Hibernate schema validation enabled.

Further integration testing, security hardening, deployment configuration and production readiness work remain.

## Future Enhancements

- Real-time store monitoring
- Advanced demand forecasting
- Intelligent inventory optimisation
- Cross-branch stock recommendations
- AI-driven operational insights
- Redis caching and coordination
- Cloud deployment and CI/CD
- Comprehensive automated integration testing

## Disclaimer

BrewOps AI is an independent educational and portfolio project created to demonstrate enterprise full-stack development and AI integration concepts. It does not represent an actual coffeehouse company's internal systems.