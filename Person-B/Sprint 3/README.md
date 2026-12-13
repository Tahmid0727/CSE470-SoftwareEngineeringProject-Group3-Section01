# ISP Management & Helpdesk System — Person B (Sprint 3)

Standalone package/service module. Cross-member integration is intentionally deferred to Sprint 4.

## Sprint 3 deliverables
- Embedded H2 persistence for ServicePackage (no separate database installation)
- Existing REST CRUD API retained
- Customer-facing package catalogue at `/`
- Catalogue loads active plans from `GET /api/packages/active`
- Responsive cards display plan name, speed, description, monthly price
- Refresh, loading, empty, and API-unavailable states
- Bean Validation retained

## Technology
Java 17, Spring Boot 3.5.6, Spring Web, Spring Data JPA, Bean Validation, H2, Maven, HTML, CSS, JavaScript.

## Run
From this directory:
```bash
mvn spring-boot:run
```
Open `http://localhost:8080`. No separate database server or credentials are required.

## API
| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/packages` | List all packages |
| GET | `/api/packages/active` | List active packages |
| GET | `/api/packages/{id}` | Fetch by ID |
| POST | `/api/packages` | Create package (201) |
| PUT | `/api/packages/{id}` | Update package |
| DELETE | `/api/packages/{id}` | Soft-deactivate package (204) |

Example create/update JSON:
```json
{
  "name": "Fiber 50 Mbps",
  "speedMbps": 50,
  "monthlyPrice": 1500,
  "description": "Fiber internet plan",
  "status": "ACTIVE"
}
```

## Sprint 4 integration boundary
Authentication, billing/subscriptions, helpdesk, shared navigation, and shared database integration with other members are not included in this standalone Sprint 3 deliverable.

## Notes
Do not commit local database files, secrets, or Maven's generated `target/` directory.
