# CampusConnect – Modern Academic Management System with QR Verification & AI Copilot

**CampusConnect** is an academic management system built using **Java 17, Spring Boot 3.5.5, Thymeleaf, and SQLite**.

It includes two key features:

1. **QR-Verifiable Transcripts:** PDF transcript generation with SHA-256 integrity hashes and QR-based verification.
2. **CampusCopilot AI Agent:** An academic assistant for campus analytics, course recommendations, student audits, and enrollment actions.

## Table of Contents
1. System Architecture
2. Project Structure
3. Key Features
4. Database Schema
5. Routes and Endpoints
6. Installation and Setup
7. Demo Guide

## System Architecture

CampusConnect follows a layered architecture:

- **Presentation:** Thymeleaf templates, HTML, CSS
- **Controller:** Handles application requests
- **Service:** Business logic, transcript generation, QR generation, AI operations
- **Repository:** Spring Data JPA / Hibernate
- **Database:** SQLite

## Key Features

### 1. QR-Verifiable Transcripts
- Generates PDF transcripts.
- Calculates SHA-256 hashes for transcript data.
- Creates QR codes using ZXing.
- Provides a verification portal to check transcript credentials.

### 2. CampusCopilot AI Agent
- Campus analytics and overview.
- Course recommendations.
- At-risk student identification.
- Student academic audits.
- Enrollment actions through the agent.
- Optional Google Gemini integration, with an offline fallback mode.

### 3. Academic Administration
- Student management.
- Course catalog management.
- Student-course enrollment.
- Validation and duplicate enrollment prevention.

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5.5 |
| Frontend | Thymeleaf, HTML, CSS, JavaScript |
| Database | SQLite |
| ORM | Spring Data JPA / Hibernate |
| QR Generation | ZXing |
| PDF Generation | OpenPDF |
| Security / Integrity | SHA-256 |
| Build Tool | Apache Maven |
| AI Integration | Google Gemini API (optional) |

## Database Schema

| Table | Purpose |
|---|---|
| `students` | Student information |
| `courses` | Course details |
| `enrollments` | Student-course relationships |
| `transcript_credentials` | Transcript verification records |

## Main Routes

| Method | Route | Description |
|---|---|---|
| GET | `/` | Dashboard |
| GET | `/students` | Student directory |
| GET | `/courses` | Course catalog |
| GET | `/enrollments` | Enrollment management |
| GET | `/verify` | Transcript verification |
| GET | `/copilot` | CampusCopilot workspace |
| POST | `/api/agent/chat` | AI agent interaction |

## Installation and Setup

### Requirements
- Java JDK 17 or higher
- Apache Maven 3.9 or higher

### Run locally

1. Clone the repository:

   ```bash
   git clone https://github.com/chandra-bhooshan/CampusConnect.git
   ```

2. Open the project folder:

   ```bash
   cd CampusConnect
   ```

3. Run the application:

   ```bash
   mvn spring-boot:run
   ```

4. Open your browser:

   `http://localhost:8080`

## Project Structure

```text
CampusConnect/
├── src/
│   └── main/
│       ├── java/com/campusconnect/
│       │   ├── controller/
│       │   ├── model/
│       │   ├── repository/
│       │   └── service/
│       └── resources/
│           ├── application.properties
│           ├── static/
│           └── templates/
├── data/
├── pom.xml
├── README.md
└── .gitignore
```

## Demo Guide

1. Open the dashboard.
2. Explore student and course management.
3. Create an enrollment.
4. Generate a student transcript.
5. Scan the QR code and verify the transcript.
6. Test CampusCopilot with analytics or course recommendation requests.

## Future Enhancements
- Mobile application.
- Advanced AI capabilities.
- Cloud integration.
- Notification system.
- Improved analytics and reporting.

## Developer

**Chandra Bhooshan Kumar**

[LinkedIn](https://www.linkedin.com/in/chandra-bhooshan-kumar-97115933a/) · [GitHub](https://github.com/chandra-bhooshan)

---

*CampusConnect – Modern Academic Management System.*