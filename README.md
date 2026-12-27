# Campus Placement Intelligence & Eligibility Dashboard - Java Backend

High-performance enterprise REST API built with **Java 21**, **Spring Boot 3.4**, **Spring Data JPA**, **Spring Security (BCrypt + JWT)**, **Caffeine Cache**, and **Apache POI** for campus placement screening, predictive readiness scoring, company cutoff matching, application workflow management, and real-time analytics.

---

## Tech Stack (Java Full Stack)

- **Runtime**: Java 21 LTS (with Virtual Threads enabled)
- **Framework**: Spring Boot 3.4.1 (Spring Web, Spring Data JPA, Spring Security, Validation, Actuator)
- **Caching**: Caffeine high-speed in-memory cache (`analyticsSummary`) with automatic eviction on mutations
- **Exports & Imports**: Apache POI 5.3 (`.xlsx` styled workbooks & import) + Apache Commons CSV
- **API Docs**: SpringDoc OpenAPI 3 / Swagger UI at `/docs`
- **Database**: Embedded H2 (zero-config default) + PostgreSQL & MySQL production support via `DATABASE_URL`

---

## Key Features

- **Multi-Criteria Eligibility Filter Engine** (`POST /api/eligibility/evaluate`):
  - Dynamic screening across CGPA, 10th/12th marks, active & historical backlogs, branches, gender diversity, and skills.
- **AI Placement Readiness Score & Pillar Insights** (`GET /api/analytics/student-insights/{id}`):
  - Cohort rank, percentile, 5-pillar score breakdown, and personalized drive recommendations.
- **Application Pipeline Workflow** (`PATCH /api/applications/{id}/status`):
  - TPO Admins advance applicants (`Applied` -> `Shortlisted` -> `Interview Scheduled` -> `Selected` / `Rejected`) with automatic student placement status sync.
- **What-If Career Simulator** (`POST /api/eligibility/what-if-simulator`) & **Skill Gap Analyzer** (`POST /api/eligibility/skill-gap`).
- **Real-Time Analytics & Leaderboard** (`GET /api/analytics/summary`):
  - Department breakdowns, CGPA & backlog histograms, top skills, recruiter conversion stats, and readiness leaderboard.
- **One-Click Exports & Bulk Cohort Import**:
  - Styled `.xlsx` Excel and `.csv` exports + bulk `.csv`/`.xlsx` student ingestion.

---

## Local Setup & Execution

```bash
# Run with Maven Wrapper (no global Maven install required)
./mvnw spring-boot:run

# Or on Windows
mvnw.cmd spring-boot:run
```

Interactive Swagger API docs: `http://localhost:8000/docs`  
Health endpoint: `http://localhost:8000/health`

---

## Deploying to Render (Docker)

1. Connect `https://github.com/sanghavimaganti/Campus-Placement-Intelligence_backend` on [Render](https://render.com).
2. Ensure **Environment** is set to **Docker** (uses the included multi-stage `Dockerfile` and `render.yaml`).
3. Health Check Path: `/health`.
4. (Optional) Add `DATABASE_URL` for managed PostgreSQL/MySQL persistence.
