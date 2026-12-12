# 🛡️ FinSentinel — Intelligent Banking & AI-Powered Fraud Detection

\<p align="center">   \<strong>A secure digital banking platform with intelligent fraud detection, real-time risk assessment, and analyst-driven fraud monitoring.\</strong> \</p>

\<p align="center">   \<a href="[https://finsentinel-frontend.onrender.com](https://finsentinel-frontend.onrender.com)">Live Demo\</a> •   \<a href="[https://github.com/anurag-2705/FinSentinel](https://github.com/anurag-2705/FinSentinel)">GitHub Repository\</a> \</p>

\<p align="center">   \<img src="[https://img.shields.io/badge/Java-21-orange?logo=openjdk](https://img.shields.io/badge/Java-21-orange?logo=openjdk)" />   \<img src="[https://img.shields.io/badge/Spring%20Boot-Backend-6DB33F?logo=springboot](https://img.shields.io/badge/Spring%20Boot-Backend-6DB33F?logo=springboot)" />   \<img src="[https://img.shields.io/badge/React-19-61DAFB?logo=react](https://img.shields.io/badge/React-19-61DAFB?logo=react)" />   \<img src="[https://img.shields.io/badge/Python-FastAPI-009688?logo=fastapi](https://img.shields.io/badge/Python-FastAPI-009688?logo=fastapi)" />   \<img src="[https://img.shields.io/badge/PostgreSQL-Database-4169E1?logo=postgresql](https://img.shields.io/badge/PostgreSQL-Database-4169E1?logo=postgresql)" />   \<img src="[https://img.shields.io/badge/Docker-Containerized-2496ED?logo=docker](https://img.shields.io/badge/Docker-Containerized-2496ED?logo=docker)" /> \</p>

---

## 🌐 Live Application

**Frontend:** [https://finsentinel-frontend.onrender.com](https://finsentinel-frontend.onrender.com)

**Backend:** [https://finsentinel-backend-p60i.onrender.com](https://finsentinel-backend-p60i.onrender.com)

> FinSentinel is a demonstration banking application. Do not use real financial information or treat it as an actual banking service.

---

## 📖 About the Project

FinSentinel is a full-stack intelligent banking and fraud monitoring platform designed to demonstrate how modern banking systems can combine secure transaction management with machine learning-based fraud detection.

Traditional banking applications primarily focus on managing accounts and processing transactions. FinSentinel extends this functionality by integrating an AI-powered fraud detection service that evaluates transaction risk and helps fraud analysts investigate suspicious activities.

The platform provides separate experiences for customers, fraud analysts, and administrators through role-based access control.

### 🎯 Key Objectives

- Build a secure digital banking application.
- Implement authentication and role-based authorization.
- Manage deposits, withdrawals, and fund transfers.
- Detect potentially fraudulent transactions using Machine Learning.
- Explain fraud predictions using SHAP.
- Provide dashboards for fraud monitoring and analytics.
- Enable analysts to investigate and manage fraud alerts.
- Provide administrators with user and role management capabilities.

---

## 📸 Application Screenshots

### 1. Fraud Intelligence Dashboard

The analyst dashboard provides an overview of fraud monitoring operations.

Features:

- Total fraud alerts.
- Open alerts.
- Unassigned alerts.
- High-risk alerts.
- Pending transaction amounts.
- Analyst workload summary.

### 2. Fraud Analytics

Monitor transaction risk and fraud trends through analytics.

Features:

- Assessed transactions.
- Flagged transactions.
- Blocked transactions.
- Blocked transaction amounts.
- Daily fraud trends.
- Date-range filtering.
- CSV and PDF report exports.

### 3. Fraud Alert Management

A dedicated interface for fraud analysts to investigate suspicious transactions.

Features:

- View fraud alerts.
- Assign alerts to analysts.
- Review suspicious transactions.
- Approve or reject held transactions.
- Confirm transaction blocking.
- Track investigation status.

### 4. Digital Banking & Transactions

Customers can manage their banking activity through a dedicated interface.

Features:

- Banking account overview.
- Available balance.
- Account management.
- Simulated deposits.
- Withdrawals.
- Own-account transfers.
- Beneficiary management.
- Transaction history.

### 5. Analyst Management

Monitor analyst investigation performance and workload.

Features:

- Total assigned alerts.
- Open investigations.
- Alerts under review.
- Resolved investigations.
- Individual analyst workload.
- Analyst performance monitoring.

### 6. Customer Dashboard

Customers receive a dedicated banking dashboard with:

- Available balance.
- Total accounts.
- Active accounts.
- Account management.
- Transaction operations.

> Add your screenshots to `docs/screenshots/` and embed them here using GitHub image paths.

---

## ✨ Features

### 🔐 1. Authentication & Security

- User registration.
- Email verification.
- Resend verification email.
- Secure login and logout.
- JWT-based authentication.
- Access token and refresh token management.
- Token revocation.
- BCrypt password hashing.
- Role-based access control.
- Account suspension and reactivation.

### 👤 2. Role-Based Access Control

FinSentinel supports three primary roles:

| Role          | Responsibilities                                             |
| ------------- | ------------------------------------------------------------ |
| CUSTOMER      | Manage banking accounts and transactions                     |
| FRAUD_ANALYST | Monitor fraud alerts and investigate suspicious transactions |
| ADMIN         | Manage users, roles, and account access                      |

### 🏦 3. Digital Banking

- Create and manage banking accounts.
- Deposit money.
- Withdraw money.
- Transfer funds between accounts.
- Manage beneficiaries.
- View transaction history.
- Monitor account balances.

### 🤖 4. AI-Powered Fraud Detection

The platform integrates a Python-based Machine Learning service to assess transaction risk.

**Machine Learning capabilities:**

- Transaction risk assessment.
- Random Forest classification.
- Fraud probability scoring.
- Risk categorization.
- SHAP-based prediction explanations.

**Risk classification:**

| Risk Score | Risk Level |
| ---------- | ---------- |
| ≥ 0.70     | HIGH       |
| ≥ 0.30     | MEDIUM     |
| < 0.30     | LOW        |

The fraud assessment service evaluates transaction information and returns a risk score to the banking backend.

### 🧠 5. Explainable AI with SHAP

FinSentinel integrates SHAP (SHapley Additive exPlanations) to make machine learning predictions more interpretable.

Instead of returning only a fraud probability, the ML service can provide feature-level explanations showing which factors influenced a prediction.

This helps fraud analysts better understand suspicious transactions.

### 🚨 6. Fraud Alert Management

Fraud analysts can investigate and manage suspicious transactions.

Supported review actions include:

- Assign alerts.
- Approve held transactions.
- Reject held transactions.
- Confirm transaction blocking.
- Monitor investigation progress.

### 📊 7. Fraud Analytics & Reporting

The analytics dashboard provides:

- Fraud detection metrics.
- Transaction assessment statistics.
- Flagged and blocked transaction statistics.
- Daily fraud trends.
- Date-range filtering.
- CSV exports.
- PDF exports.

### ⚙️ 8. Admin Management

Administrators can manage platform users and access permissions.

Capabilities include:

- View registered users.
- Search and filter users.
- Assign roles.
- Remove roles.
- Suspend accounts.
- Reactivate accounts.
- Monitor account status.

---

## 🏗️ System Architecture

FinSentinel uses a multi-service architecture.

```text
                   ┌─────────────────────────┐
                   │      React Frontend     │
                   │       React + Vite      │
                   └────────────┬────────────┘
                                │
                                │ REST API
                                ▼
                   ┌─────────────────────────┐
                   │    Spring Boot Backend  │
                   │        Java 21          │
                   │                         │
                   │ Authentication          │
                   │ Banking Operations      │
                   │ Fraud Management        │
                   │ Role-Based Security     │
                   └───────┬─────────┬───────┘
                           │         │
                ┌──────────┘         └──────────┐
                ▼                               ▼
      ┌──────────────────┐           ┌──────────────────┐
      │   PostgreSQL     │           │   FastAPI ML     │
      │    Database      │           │     Service      │
      │                  │           │                  │
      │ Users            │           │ Random Forest    │
      │ Accounts         │           │ Risk Assessment  │
      │ Transactions     │           │ SHAP Explain     │
      │ Fraud Alerts     │           │                  │
      └──────────────────┘           └──────────────────┘
```

### Transaction Fraud Assessment Flow

1. A customer initiates a transaction.
2. The Spring Boot backend validates the transaction.
3. Transaction information is sent to the ML service.
4. The Random Forest model evaluates the transaction.
5. The ML service returns a fraud risk score.
6. SHAP generates feature-level explanations.
7. The backend processes the assessment and applicable fraud rules.
8. Suspicious transactions can generate alerts for analyst review.
9. Fraud analysts investigate and take appropriate actions.

---

## 🛠️ Technology Stack

| Category            | Technologies                 |
| ------------------- | ---------------------------- |
| Backend             | Java 21, Spring Boot         |
| Security            | Spring Security, JWT, BCrypt |
| Frontend            | React 19, TypeScript, Vite   |
| UI                  | CSS, Lucide React            |
| Charts              | Recharts                     |
| HTTP Client         | Axios                        |
| Database            | PostgreSQL                   |
| Database Migration  | Flyway                       |
| Machine Learning    | Python, Scikit-learn         |
| ML API              | FastAPI                      |
| Explainable AI      | SHAP                         |
| Model Serialization | Joblib                       |
| Containerization    | Docker                       |
| Backend Build       | Maven                        |
| Frontend Deployment | Render                       |
| Backend Deployment  | Render                       |
| Database Hosting    | Supabase                     |
| Email Delivery      | Brevo                        |

---

## 📂 Project Structure

```text
FinSentinel/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/finsentinel/
│   │   │   │   ├── account/
│   │   │   │   ├── admin/
│   │   │   │   ├── auth/
│   │   │   │   ├── config/
│   │   │   │   ├── fraud/
│   │   │   │   ├── transaction/
│   │   │   │   └── user/
│   │   │   │
│   │   │   └── resources/
│   │   │       ├── db/migration/
│   │   │       └── application.properties
│   │   │
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   └── ...
│   ├── package.json
│   └── vite.config.ts
│
├── ml-service/
│   ├── app/
│   │   └── main.py
│   ├── models/
│   │   └── fraud_model.joblib
│   └── requirements.txt
│
├── docker-compose.yml
└── README.md
```

---

## 🚀 Getting Started

Follow these steps to run FinSentinel locally.

### Prerequisites

Install the following:

- Java 21 or later.
- Node.js and npm.
- Python 3.10 or later.
- PostgreSQL or Docker Desktop.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/anurag-2705/FinSentinel.git

cd FinSentinel
```

### 2. Start PostgreSQL

If Docker Compose is configured:

```bash
docker compose up -d
```

Make sure PostgreSQL is running before starting the backend.

### 3. Configure Backend

Navigate to the backend:

```bash
cd backend
```

Configure the required database and application environment variables in your local environment.

The production configuration uses environment-based settings for:

- Database URL.
- Database username.
- Database password.
- JWT secret.
- Verification URL.
- ML service URL.
- Allowed CORS origins.

Never commit actual credentials or API keys.

### 4. Run Spring Boot Backend

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

Backend runs on:

```text
http://localhost:8080
```

### 5. Run the ML Service

Open another terminal:

```bash
cd ml-service
```

Create and activate a Python virtual environment:

```bash
python -m venv venv
```

Windows:

```powershell
.\venv\Scripts\Activate.ps1
```

Install dependencies:

```bash
pip install -r requirements.txt
```

Start the FastAPI service:

```bash
uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload
```

ML service:

```text
http://localhost:8001
```

FastAPI documentation:

```text
http://localhost:8001/docs
```

Ensure the trained model file is available at the expected model path.

### 6. Run React Frontend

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

Frontend:

```text
http://localhost:5173
```

---

## 🔑 Environment Configuration

Configure secrets through environment variables rather than hardcoding them.

### Backend

| Variable                 | Purpose                   |
| ------------------------ | ------------------------- |
| `SPRING_PROFILES_ACTIVE` | Application profile       |
| `DB_URL`                 | PostgreSQL connection URL |
| `DB_USERNAME`            | Database username         |
| `DB_PASSWORD`            | Database password         |
| `JWT_SECRET`             | JWT signing secret        |
| `VERIFICATION_BASE_URL`  | Email verification URL    |
| `ML_SERVICE_URL`         | FastAPI service URL       |
| `CORS_ALLOWED_ORIGINS`   | Allowed frontend origins  |

### ML Service

Configure the model path and other required settings according to the ML service implementation.

### Email Service

Brevo transactional email delivery requires:

- A valid Brevo API key.
- A verified sender address.
- Correct email verification configuration.

Do not publish API keys, database credentials, JWT secrets, or other sensitive values.

---

## 🧪 Testing

### Backend Tests

From the backend directory:

```powershell
.\mvnw.cmd test
```

### Frontend Lint

```bash
npm run lint
```

### Frontend Production Build

```bash
npm run build
```

---

## ☁️ Deployment

FinSentinel is deployed using:

| Component           | Hosting                         |
| ------------------- | ------------------------------- |
| React Frontend      | Render Static Site              |
| Spring Boot Backend | Render Web Service              |
| PostgreSQL          | Supabase                        |
| ML Service          | Configurable FastAPI deployment |

Production configuration uses environment variables to separate deployment settings from application source code.

---

## 🔒 Security Considerations

Security is an important part of FinSentinel's architecture.

Implemented security features include:

- BCrypt password hashing.
- JWT-based authentication.
- Refresh token management.
- Revoked access token tracking.
- Role-based authorization.
- Email verification.
- Account suspension and reactivation.
- Environment-based secret management.
- CORS configuration.

**Important:** FinSentinel is an educational demonstration project and has not been certified for real-world financial transactions or production banking compliance.

---

## 🔮 Future Enhancements

Potential improvements include:

- Advanced fraud detection models.
- Model retraining pipelines.
- Real-time transaction monitoring.
- Kafka-based transaction event processing.
- Redis caching.
- Advanced anomaly detection.
- Improved fraud investigation workflows.
- Automated fraud notification system.
- Model performance monitoring.
- CI/CD automation.
- Comprehensive integration and security testing.

---

## 👨‍💻 Author

**Anurag Bhardwaj**

B.Tech — Computer Science & Engineering (AI & ML)

Heritage Institute of Technology, Kolkata

- GitHub: [https://github.com/anurag-2705](https://github.com/anurag-2705)
- Project: [https://github.com/anurag-2705/FinSentinel](https://github.com/anurag-2705/FinSentinel)
- Live Application: [https://finsentinel-frontend.onrender.com](https://finsentinel-frontend.onrender.com)
