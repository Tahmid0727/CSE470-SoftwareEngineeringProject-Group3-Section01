# ISP Management and Helpdesk System

## Person B — ISP Packages & Service Management

### Project Overview
This module is part of the ISP Management and Helpdesk System developed for the CSE470 Software Engineering course. It handles internet package management and service-related backend operations.

### Sprint 2 Implementation
- Spring Boot backend setup
- Service package entity and database model
- Package repository using Spring Data JPA
- Service layer for package operations
- REST API controller
- Package CRUD operations
- Input validation
- Soft deletion (deactivation) of packages
- H2 database integration for development and testing

### API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/packages` | Retrieve all packages |
| GET | `/api/packages/active` | Retrieve active packages |
| GET | `/api/packages/{id}` | Retrieve a package by ID |
| POST | `/api/packages` | Create a new package |
| PUT | `/api/packages/{id}` | Update an existing package |
| DELETE | `/api/packages/{id}` | Deactivate a package |

### Technologies Used
- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA
- H2 Database
- Maven
- Bean Validation

### Database
H2 is currently used as the development database. MySQL integration is planned for a later sprint.

### Running the Application
Run `IspManagementApplication.java` from VS Code, or use:

```bash
mvn spring-boot:run
```

The application runs locally at:

`http://localhost:8080`

### Current Status
Sprint 2 backend implementation is completed. MySQL integration, frontend development, and additional service-management functionality will be implemented in future sprints.
