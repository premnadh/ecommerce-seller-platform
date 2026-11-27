# E-commerce Seller Management Platform

A seller-focused e-commerce backend built with Java 21 and Spring Boot. The platform provides seller authentication, seller-scoped product and inventory management, order and payment workflows, and operational analytics.

The current implementation is a modular monolith backed by PostgreSQL. The README distinguishes implemented backend capabilities from planned platform components so that the project status remains clear.

## Implemented capabilities

- **Seller identity and access:** seller registration, password hashing and JWT-based authentication.
- **Product management:** create, retrieve and update seller-owned product listings and product status.
- **Inventory management:** initialise stock, adjust quantities, reserve and release stock, inspect low-stock items and view inventory movement history.
- **Order management:** create and retrieve orders, enforce seller ownership, and cancel eligible orders.
- **Payment workflows:** model payment outcomes, including confirmed, pending, failed and cancelled order states; recognised sales revenue is based on confirmed orders.
- **Seller analytics:** currency-separated order and revenue overview, daily sales, top products and inventory summaries.
- **Tenant isolation:** seller identity is taken from the authenticated JWT subject for API operations, with seller-scoped persistence queries.
- **Database migrations:** Flyway manages schema migrations; Hibernate validates the mapped schema.

## Technology stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Application framework | Spring Boot 4.1.2 |
| API | Spring MVC / REST |
| API documentation | OpenAPI 3, springdoc-openapi 3.2.1, Swagger UI |
| Security | Spring Security, OAuth 2.0 Resource Server, JWT |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL 17 |
| Database migrations | Flyway |
| Build | Maven |
| Unit and web-layer tests | JUnit 5, Mockito, Spring MVC Test |
| Database integration tests | Testcontainers with PostgreSQL |
| Local database | Docker Compose |

Redis, Kafka, a React frontend, and asynchronous event-processing infrastructure are part of the broader platform direction, but are not represented here as completed features.

## API overview

All endpoints are under `/api/v1`. Protected endpoints require a valid bearer access token. Seller-scoped operations use the seller ID in the authenticated JWT; clients do not supply a seller ID to select another tenant.

### OpenAPI and Swagger UI

The API contract is generated from the Spring MVC controllers, request/response DTOs and validation annotations.

When the backend is running locally, open:

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

The documentation endpoints are publicly accessible. Operations that require authentication are marked with the `bearerAuth` JWT security scheme. In Swagger UI, select **Authorize** and paste the access token returned by seller login. Seller registration and login remain public operations.

### Authentication and seller identity

Seller registration and authentication are implemented in the security and seller application layers. Use the authentication API's generated access token as:

```http
Authorization: Bearer <access-token>
```

### Products

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/products` | Create a product |
| GET | `/api/v1/products` | List the authenticated seller's products |
| GET | `/api/v1/products/{productId}` | Retrieve a seller-owned product |
| PUT | `/api/v1/products/{productId}` | Update product details |
| PATCH | `/api/v1/products/{productId}/status` | Change product status |

### Inventory

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/inventory/{productId}` | Initialise inventory |
| GET | `/api/v1/inventory` | List the seller's inventory |
| GET | `/api/v1/inventory/low-stock` | List low-stock inventory |
| GET | `/api/v1/inventory/{productId}` | Retrieve inventory for a product |
| PATCH | `/api/v1/inventory/{productId}/adjustments` | Adjust stock |
| POST | `/api/v1/inventory/{productId}/reservations` | Reserve stock |
| POST | `/api/v1/inventory/{productId}/releases` | Release reserved stock |
| GET | `/api/v1/inventory/{productId}/movements` | Retrieve inventory movement history |

### Orders and payment workflows

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/orders` | Create an order |
| GET | `/api/v1/orders` | List the seller's orders |
| GET | `/api/v1/orders/{orderId}` | Retrieve a seller-owned order |
| POST | `/api/v1/orders/{orderId}/cancel` | Cancel an eligible order |

Order creation requires an `Idempotency-Key` request header. Order items retain purchase-time product details so historical orders do not rely on mutable product listings.

### Seller analytics

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/analytics/overview` | Order counts and recognised revenue, grouped by currency |
| GET | `/api/v1/analytics/sales` | Daily confirmed sales, grouped by date and currency |
| GET | `/api/v1/analytics/top-products` | Top-selling products for the requested period |
| GET | `/api/v1/analytics/inventory` | Tracked products, low-stock count and stock totals |

The sales and top-products endpoints accept optional ISO date parameters:

```http
GET /api/v1/analytics/sales?startDate=2026-11-01&endDate=2026-11-27
GET /api/v1/analytics/top-products?startDate=2026-11-01&endDate=2026-11-27
```

When omitted, the service applies its default reporting date range. Revenue is kept separate by currency rather than adding values with different currency units. Confirmed orders contribute to recognised revenue; pending and failed payments do not.

## Run locally

### Prerequisites

- Java 21
- Docker Desktop with Docker Compose
- Git

### 1. Clone the repository

```bash
git clone https://github.com/premnadh/ecommerce-seller-platform.git
cd ecommerce-seller-platform
```

### 2. Configure environment variables

Create a local `.env` file from the example:

```bash
cp .env.example .env
```

Set a local PostgreSQL password in `.env`. The example file contains placeholders only; do not commit real credentials.

The backend also requires `JWT_SECRET_BASE64`, a Base64-encoded secret suitable for the application's JWT configuration. Generate a local value and append it to `.env`:

```bash
echo "JWT_SECRET_BASE64=$(openssl rand -base64 32 | tr -d '\\n')" >> .env
```

Keep the secret private and do not reuse a production secret for local development.

The environment variables used by the backend include:

| Variable | Purpose |
|---|---|
| `POSTGRES_DB` | PostgreSQL database name |
| `POSTGRES_USER` | PostgreSQL application user |
| `POSTGRES_PASSWORD` | Local database password |
| `POSTGRES_PORT` | Host port mapped to PostgreSQL |
| `JWT_SECRET_BASE64` | Base64-encoded JWT signing secret |

### 3. Start PostgreSQL

From the repository root:

```bash
docker compose up -d postgres
docker compose ps
```

Wait until the PostgreSQL service reports healthy.

### 4. Run the backend

```bash
cd backend
set -a
source ../.env
set +a
./mvnw spring-boot:run
```

Flyway applies the database migrations at application startup. The application uses Hibernate schema validation rather than generating schema changes automatically.

The backend's actuator health endpoint is available at:

```http
GET /actuator/health
```

Swagger UI is available at `http://localhost:8080/swagger-ui.html`, and the raw OpenAPI document is at `http://localhost:8080/v3/api-docs`.

## Run tests

From the `backend/` directory:

Run the complete test suite:

```bash
./mvnw clean test
```

Run only the analytics service integration tests:

```bash
./mvnw -Dtest=AnalyticsServiceIntegrationTest test
```

Run only the analytics controller tests:

```bash
./mvnw -Dtest=AnalyticsControllerTest test
```

The integration tests use Testcontainers and PostgreSQL 17. Docker must be available when running those tests.

The application context integration test also checks that the OpenAPI document can be retrieved without authentication and includes the configured JWT bearer scheme.

## Architecture and engineering considerations

The backend is organised by business capability, with API, application, domain and repository responsibilities separated within modules.

Current engineering considerations include:

- JWT-authenticated seller context and seller-scoped data access.
- Password hashing and authenticated API access.
- Database-backed persistence with versioned Flyway migrations.
- Inventory reservation and release workflows with concurrency-focused tests.
- Idempotency support for order creation.
- Purchase-time order item snapshots.
- Currency-aware analytics that avoid combining unlike currencies.
- UTC-based daily sales grouping and date-range validation.
- Unit, web-layer and PostgreSQL integration tests.

## Repository layout

```text
.
├── backend/                 # Spring Boot application and tests
├── docs/                    # Project documentation
├── docker-compose.yml       # Local PostgreSQL service
├── .env.example             # Local environment-variable template
└── README.md
```

## Development status

The seller authentication, product, inventory, order/payment and seller analytics backend capabilities listed above are implemented and covered by automated tests.

Frontend development, Redis caching, Kafka-based event processing and related distributed infrastructure remain future work. The broader architecture may evolve as these components are introduced; the README will be updated as implementation and verification progress.
