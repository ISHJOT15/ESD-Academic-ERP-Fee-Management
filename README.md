# Academic ERP — Module 6.2: CRUD Fee Details (Accounts Department)

**Student:** Ishjot Singh Makker  
**Roll Number:** MT2026038  
**Course:** Enterprise Software Development (ESD) Mini Project  

## Overview
Implements **Module 6.2 (CRUD Fee Details)** from the Academic-ERP specification with **Google OAuth 2.0 + Role-Based Access Control (RBAC)**:
- **Admin (`ROLE_ADMIN`):** Accounts department employees (e.g., `m.ishjot@gmail.com` in `Employees` with `Departments.name = 'Accounts'`) can create, read, update, and delete fee details for **individual students** as well as **entire domains** (bulk assignment to all students in a domain).
- **Normal User (`ROLE_USER`):** Separate student / non-Accounts Google accounts receive read-only access to their own fee status (`/api/my/fees`) and receive structured `403 Forbidden` responses on `/api/admin/**` endpoints.
- **Validation & Exception Handling:** All expected validation, authentication, authorization, missing-resource, empty-domain, and payment-conflict errors return structured `ApiError` JSON responses (`400`, `401`, `403`, `404`, `409`), never `500`.

## Project Structure
- `database/`:
  - `create_academic_erp.sql`: DDL creating database `academic_erp` and tables without foreign keys
  - `alter_academic_erp.sql`: Foreign keys, unique constraints, check constraints, and indexes
  - `insert_academic_erp.sql`: Initial seed data (Departments, Employees, Domains, Students, Bills, Student_Bills, Student_Payment)
- `backend/`: Spring Boot 3.3.5 (Java 17, Spring Data JPA, Spring Security, Nimbus Google ID Token verification + HS256 JWT, MySQL 8/9, OpenAPI/Swagger)
- `frontend/`: React 19 + Vite 7 SPA with Google Identity Services Sign-In, Admin Fee Console, and Normal User Fee Portal
- `docs/`:
  - `Database_Design.pdf`: Deliverable #2 (Conceptual Class Diagram, Logical OR Mapping, Implementation Scripts)
  - `Project_Report.pdf`: Final Submission Report (Architecture, API Docs, Test/Exception Verification, Viva Modification Guide)

## Database Setup (MySQL)
```bash
brew services start mysql
mysql -u root < database/create_academic_erp.sql
mysql -u root < database/alter_academic_erp.sql
mysql -u root < database/insert_academic_erp.sql
```

> **Note for Normal User Demo:** Update the student email in `database/insert_academic_erp.sql` (or run `UPDATE Students SET email = '<second-gmail>' WHERE roll_number = 'MT2026038';`) to link your second Google account to student `MT2026038`. Any other Google account not in `Employees(Accounts)` also logs in cleanly as `ROLE_USER`.

## Google OAuth Setup (2-Minute Configuration)
1. Go to [Google Cloud Console → APIs & Services → Credentials](https://console.cloud.google.com/apis/credentials).
2. Create an **OAuth 2.0 Client ID** (Application type: **Web application**).
3. Under **Authorized JavaScript origins**, add:
   - `http://localhost:5173`
   - `http://localhost:8080`
4. Copy `.env.example` to `.env` in the project root and paste your Client ID (the backend loads `.env` automatically and exposes the Client ID to the frontend via `/api/auth/config`):
```bash
cp .env.example .env
# Edit .env and set GOOGLE_CLIENT_ID=your-client-id.apps.googleusercontent.com
```
5. On the Google Cloud **OAuth consent screen**, if Publishing status is **Testing**, add **both** `m.ishjot@gmail.com` (Admin) and your second Normal User email under **Test users**.

## Running the Application
### 1. Start Backend (`http://localhost:8080`)
```bash
cd backend
mvn spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 2. Start Frontend (`http://localhost:5173`)
```bash
cd frontend
npm install
npm run dev
```

## Running Automated Tests
```bash
# Backend integration tests (H2 MySQL mode)
cd backend && mvn test

# Frontend unit/component tests & production build
cd frontend && npm test && npm run build
```
