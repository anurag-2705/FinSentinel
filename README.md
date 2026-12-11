# FinSentinel
### AI-Powered Banking & Fraud Monitoring Platform

FinSentinel is a full-stack banking and fraud monitoring platform designed to simulate secure digital banking operations while detecting, analysing, and managing potentially fraudulent transactions.

It combines a **Spring Boot backend, React frontend, PostgreSQL database, and machine learning integration** to provide banking functionality alongside fraud risk analysis and investigation tools.

The platform includes role-based access for customers, fraud analysts, and administrators, with dedicated dashboards for monitoring transactions, reviewing suspicious activity, and understanding fraud patterns.

---

## Key Features

### 1. Authentication & Security
- JWT-based authentication.
- Access and refresh token management.
- Secure password hashing using BCrypt.
- Role-based authorization.
- Customer, Fraud Analyst, and Admin roles.
- Protected API endpoints.
- Configurable token expiration.

### 2. Banking & Transaction Management
- Customer account management.
- Multiple bank accounts.
- Deposit and withdrawal operations.
- Account-to-account transfers.
- Beneficiary management.
- Beneficiary-based transfers.
- Transaction history and status tracking.
- Double-entry ledger implementation.
- Database-level protection against duplicate ledger entries.

### 3. AI-Based Fraud Detection
- Machine learning-based transaction risk prediction.
- Automated fraud risk assessment.
- Risk scoring and transaction classification.
- ALLOW, HOLD, and BLOCK decision outcomes.
- Fraud detection integration with the banking transaction workflow.
- Explainability support for understanding fraud predictions.

### 4. Fraud Monitoring Dashboard
- Total transaction monitoring.
- Open and resolved fraud alerts.
- High-risk transaction tracking.
- Fraud detection analytics.
- Transaction risk distribution.
- Fraud trends over different time periods.
- Top fraud detection rules.
- Automatic dashboard refresh.

### 5. Fraud Investigation & Review
- Fraud alert assignment.
- Automatic analyst assignment.
- Analyst workload monitoring.
- Review and investigation workflow.
- Approve or reject flagged transactions.
- Confirm transaction blocking.
- Fraud alert status tracking.

### 6. Analytics & Reporting
- 7-day, 30-day, 90-day, and all-time analytics.
- Fraud detection statistics.
- Transaction risk analysis.
- Analyst workload insights.
- CSV data export.
- PDF report generation.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend | Java 21, Spring Boot |
| Security | Spring Security, JWT, BCrypt |
| Database | PostgreSQL 17 |
| ORM | Spring Data JPA, Hibernate |
| Machine Learning | Python-based ML service integration |
| API Communication | REST APIs |
| Build Tool | Maven |
| Frontend Build | npm |
| Database Deployment | Docker |
| Backend Deployment | Render |
| Version Control | Git, GitHub |

---

## System Architecture

```text
                 ┌──────────────────────┐
                 │      React UI        │
                 │   TypeScript + Vite  │
                 └──────────┬───────────┘
                            │
                         REST API
                            │
                 ┌──────────▼───────────┐
                 │    Spring Boot      │
                 │      Backend        │
                 ├─────────────────────┤
                 │ Authentication      │
                 │ Account Management  │
                 │ Transactions        │
                 │ Fraud Detection     │
                 │ Fraud Review        │
                 │ Analytics           │
                 └───────┬───────┬─────┘
                         │       │
               ┌─────────▼──┐  ┌─▼────────────┐
               │ PostgreSQL │  │  ML Service  │
               │  Database  │  │  (Python)    │
               └────────────┘  └──────────────┘
```

### Transaction Processing Flow

1. A customer initiates a banking transaction.
2. The backend validates the request and account details.
3. The transaction is assessed by the fraud detection service.
4. A risk score and decision are generated.
5. The transaction follows the applicable processing or review workflow.
6. Ledger entries are recorded for completed transactions.
7. Suspicious transactions can be reviewed by fraud analysts.
8. Dashboard analytics reflect the updated transaction and fraud data.

---

## User Roles

| Role | Responsibilities |
|---|---|
| CUSTOMER | Manage accounts, beneficiaries, and banking transactions. |
| FRAUD_ANALYST | Monitor suspicious transactions and investigate fraud alerts. |
| ADMIN | Access administrative and fraud monitoring functionality. |

---

## Project Structure

The project is organized around separate frontend, backend, and machine learning components.

```text
FinSentinel/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   ├── public/
│   └── package.json
│
├── ml-service/
│   └── ...
│
├── README.md
└── ...
```

*The structure above is a conceptual overview. Update directory names if they differ from the actual repository.*

---

## Getting Started

Follow these instructions to run the project locally.

### Prerequisites

Install the following:

- Java 21 or later.
- Maven.
- Node.js and npm.
- PostgreSQL 17 or Docker.
- Python, if running the machine learning service locally.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/anurag-2705/FinSentinel.git
cd FinSentinel
```

### 2. Configure the Database

Start PostgreSQL using Docker:

```bash
docker run --name finsentinel-postgres \
  -e POSTGRES_DB=finsentinel \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=your_password \
  -p 5432:5432 \
  -d postgres:17
```

Configure the backend database connection using your local PostgreSQL credentials.

### 3. Configure Environment Variables

Set the required environment variables in your backend deployment or local environment.

Example:

```env
JWT_SECRET=your_secure_secret
```

Also configure the database connection, machine learning service URL, and email provider credentials if those integrations are enabled.

**Security note:** Never commit actual passwords, JWT secrets, API keys, or production credentials to GitHub.

### 4. Run the Backend

Open a terminal:

```bash
cd backend
```

Build the project:

```bash
mvn clean install
```

Start the Spring Boot application:

```bash
mvn spring-boot:run
```

The backend is configured to run on:

```text
http://localhost:8080
```

Health check:

```text
http://localhost:8080/actuator/health
```

### 5. Run the Frontend

Open another terminal:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

Open the local URL displayed by Vite in your terminal.

### 6. Run the Machine Learning Service

The machine learning component is designed to communicate with the backend through a service endpoint.

Configure the ML service URL in the backend environment and start the ML service using its own project dependencies and startup instructions.

---

## Database & Transaction Integrity

FinSentinel uses PostgreSQL for persistent banking and fraud monitoring data.

Important database concepts include:

- Relational database design.
- Account and beneficiary relationships.
- Transaction records and status tracking.
- Double-entry bookkeeping.
- Database migrations.
- Transaction integrity constraints.
- Duplicate ledger-entry prevention.

For completed financial transactions, the ledger follows the double-entry accounting principle:

**Total Debits = Total Credits**

This helps maintain consistency in financial records.

---

## Testing

The backend includes automated tests for important application functionality.

Areas covered include:

- Authentication and authorization.
- Transaction processing.
- Fraud detection workflows.
- Ledger entry creation.
- Financial transaction integrity.
- Backend service logic.

Run the backend test suite:

```bash
mvn test
```

Build the frontend:

```bash
npm run build
```

---

## Security Considerations

Security is an important part of FinSentinel's design.

Implemented security-related mechanisms include:

- JWT authentication.
- BCrypt password hashing.
- Role-based access control.
- Protected backend endpoints.
- Refresh token management.
- Environment-based secret configuration.
- Database constraints for transaction integrity.

**Disclaimer:** FinSentinel is an educational and demonstration project. It is not a certified banking system and should not be used to process real customer funds or make production financial decisions.

---

## Future Improvements

Potential areas for further development include:

- Real-time fraud alerts using WebSockets.
- Advanced fraud detection models.
- Expanded model evaluation using precision, recall, and F1-score.
- Enhanced fraud prediction explainability.
- Centralized application monitoring.
- Structured logging and alerting.
- Automated CI/CD pipelines.
- Expanded integration and security testing.
- API documentation using Swagger/OpenAPI.

---

## Why FinSentinel?

FinSentinel brings together several important software engineering concepts in one project:

- Full-stack application development.
- Java and Spring Boot backend engineering.
- Secure authentication and authorization.
- Relational database design.
- Financial transaction processing.
- Double-entry accounting.
- Machine learning integration.
- Fraud analytics and monitoring.
- Software testing and deployment.

The goal is to demonstrate how modern backend engineering and machine learning can work together to build a more intelligent financial monitoring platform.

---

## Author

**Anurag Bhardwaj**

B.Tech – Computer Science & Engineering (AI & ML)

Heritage Institute of Technology, Kolkata

- GitHub: [@anurag-2705](https://github.com/anurag-2705)
- Project: [FinSentinel](https://github.com/anurag-2705/FinSentinel)

---

⭐ If you find this project interesting, consider giving the repository a star!
