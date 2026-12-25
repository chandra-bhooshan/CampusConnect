# 🎓 CampusConnect – Modern Academic Management System with QR Verification & AI Copilot

**CampusConnect** is a full-stack, enterprise-grade Academic Management System built with **Java 17**, **Spring Boot 3.5.5**, **Thymeleaf**, and **SQLite**. 

Beyond standard CRUD operations, CampusConnect features two flagship innovations:
1. **Tamper-Proof QR-Verifiable Transcripts**: Instant PDF transcript generation with SHA-256 cryptographic seals and live smartphone QR verification.
2. **CampusCopilot AI Agent**: A dual-mode intelligent academic advisor and action engine capable of course recommendations, at-risk student credit audits, and direct enrollment execution.

---

## 📑 Table of Contents
1. [System Architecture](#-system-architecture)
2. [Project Directory Structure](#-project-directory-structure)
3. [Flagship Features](#-flagship-features)
   - [A. Tamper-Proof Transcripts & Live QR Portal](#a-tamper-proof-transcripts--live-qr-portal)
   - [B. CampusCopilot AI Agent](#b-campuscopilot-ai-agent)
   - [C. Core Academic Administration](#c-core-academic-administration)
4. [Database Schema & Entities](#-database-schema--entities)
5. [Complete Route & Endpoint Reference](#-complete-route--endpoint-reference)
6. [How to Run the Project](#-how-to-run-the-project)
7. [Step-by-Step Viva / Presentation Demo Guide](#-step-by-step-viva--presentation-demo-guide)
8. [Frequently Asked Questions (Viva Q&A)](#-frequently-asked-questions-viva-qa)

---

## 🏗️ System Architecture

CampusConnect follows a clean **Layered Architecture** with loose coupling and high cohesion:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER                              │
│   Thymeleaf Templates + Modern CSS (DM Sans & Manrope)                 │
│   • Dashboard    • Students Directory   • Course Catalog               │
│   • Enrollments  • Verify Portal        • CampusCopilot Chat & Console │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │ HTTP Requests / REST
┌──────────────────────────────────▼─────────────────────────────────────┐
│                        CONTROLLER LAYER                                │
│   • CampusController      • TranscriptController   • AiAgentController │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │ Service Invocations
┌──────────────────────────────────▼─────────────────────────────────────┐
│                         SERVICE LAYER                                  │
│   • StudentService        • CourseService          • EnrollmentService │
│   • TranscriptService     • QrCodeService (ZXing)  • AiAgentService    │
│   (PDF Generation / SHA-256 Cryptography / AI Tool Execution)          │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │ Spring Data JPA / Hibernate
┌──────────────────────────────────▼─────────────────────────────────────┐
│                       DATA ACCESS LAYER                                │
│   • StudentRepository     • CourseRepository                           │
│   • EnrollmentRepository  • TranscriptCredentialRepository             │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │ JDBC
┌──────────────────────────────────▼─────────────────────────────────────┐
│                         DATABASE LAYER                                 │
│   SQLite Embedded Database (data/campus_connect.db)                    │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 📂 Project Directory Structure

```
CampusConnect/
├── data/
│   └── campus_connect.db              # Auto-generated SQLite database file
├── src/
│   ├── main/
│   │   ├── java/com/campusconnect/
│   │   │   ├── CampusConnectApplication.java   # Spring Boot Main Entrypoint
│   │   │   ├── controller/
│   │   │   │   ├── CampusController.java       # Handles Dashboard, Student, Course, Enrollment routes
│   │   │   │   ├── TranscriptController.java   # Handles PDF downloads & Public /verify routes
│   │   │   │   └── AiAgentController.java      # Handles /copilot workspace & /api/agent/chat API
│   │   │   ├── model/
│   │   │   │   ├── Student.java                # Student Entity (Name, Email, Dept, Semester)
│   │   │   │   ├── Course.java                 # Course Entity (Code, Title, Credits, Dept)
│   │   │   │   ├── Enrollment.java             # Student-Course Relationship Entity
│   │   │   │   └── TranscriptCredential.java   # Verifiable Credential (ID, SHA-256 Hash, Timestamps)
│   │   │   ├── repository/
│   │   │   │   ├── StudentRepository.java      # Spring Data JPA queries for students
│   │   │   │   ├── CourseRepository.java       # Spring Data JPA queries for courses
│   │   │   │   ├── EnrollmentRepository.java   # Spring Data JPA queries for enrollments
│   │   │   │   └── TranscriptCredentialRepository.java # Credential queries by unique ID
│   │   │   └── service/
│   │   │       ├── StudentService.java         # Student business rules & validations
│   │   │       ├── CourseService.java          # Course business rules
│   │   │       ├── EnrollmentService.java      # Enrollment constraint checks
│   │   │       ├── QrCodeService.java          # ZXing QR code generator (PNG byte stream)
│   │   │       ├── TranscriptService.java      # SHA-256 hashing & OpenPDF document generator
│   │   │       └── AiAgentService.java         # Dual-mode AI Agent (NLP, Tools, Live Actions)
│   │   └── resources/
│   │       ├── application.properties          # Server port, DB config, QR base-url, AI settings
│   │       ├── static/css/
│   │       │   └── style.css                   # Modern design system (Variables, Cards, Tables, Nav)
│   │       └── templates/
│   │           ├── dashboard.html              # Metric overview & quick actions
│   │           ├── students.html               # Student table with "📄 Transcript" button
│   │           ├── student-form.html           # Add / Edit student form
│   │           ├── courses.html                # Course catalog grid cards
│   │           ├── course-form.html            # Add / Edit course form
│   │           ├── enrollments.html            # Enrollment form & active registers
│   │           ├── verify.html                 # Public verification portal (QR target page)
│   │           ├── copilot.html                # Fullscreen AI Agent command workspace
│   │           └── fragments/
│   │               ├── sidebar.html            # Shared navigation sidebar
│   │               └── copilot-widget.html     # Floating AI chat drawer on every page
└── pom.xml                                     # Maven Dependencies (OpenPDF, ZXing, JPA, SQLite)
```

---

## 🌟 Flagship Features

### A. Tamper-Proof Transcripts & Live QR Portal

#### 💡 The Problem:
Physical paper transcripts and plain PDF documents can easily be altered or forged with PDF editing tools. Employers and universities have no instant way to verify if grades and credits are genuine.

#### 🔐 How CampusConnect Solves This:
1. **Cryptographic Fingerprint (SHA-256):**
   - When generating a transcript, the system calculates a SHA-256 hash using:
     ```
     Digest = SHA-256(Student_ID + Name + Email + Department + Semester + TotalCredits + CourseList)
     ```
   - This 64-character hash is permanently stored in the `transcript_credentials` table along with a unique Credential ID (e.g. `CC-0001-A48BC3`).
2. **Embedded Dynamic QR Code (ZXing):**
   - The PDF embeds a scannable QR code generated in memory.
   - The system automatically detects your computer's local Wi-Fi IP address (e.g., `http://192.168.1.35:8080/verify/CC-0001-XXXXXX`) so **any smartphone on the same network can scan it**.
3. **Public Verification Portal (`/verify`):**
   - Scanning the QR code (or searching the Credential ID) opens the verification portal:
     - ✅ **Green "OFFICIALLY VERIFIED & AUTHENTIC" Badge**
     - Matches the live database record to prove authenticity.
     - Displays the student's verified courses, credits, and SHA-256 fingerprint.
     - ❌ If an altered ID or revoked record is searched, it flags: **"CREDENTIAL NOT FOUND OR UNVERIFIED"**.

---

### B. CampusCopilot AI Agent

#### 💡 The Concept:
CampusCopilot is an autonomous academic agent accessible via a floating chat drawer on every page (`✦ Copilot AI`) and a dedicated fullscreen workspace (`/copilot`).

#### 🛠️ Available Agent Tools:
1. **📊 Campus Analytics Tool (`campusOverview`):**
   - Aggregates student counts, course catalogs, department distributions, and average course loads.
   - *Example Prompt:* `"Show campus overview"` or `"Give me campus stats"`.
2. **🎯 Intelligent Course Recommender (`recommendCourses`):**
   - Audits a student's enrolled courses and cross-references remaining courses in their major or electives to suggest what to take next.
   - *Example Prompt:* `"Recommend courses for Alice"` or `"What should student 1 take next?"`.
3. **⚠️ At-Risk Early Warning Engine (`findAtRiskStudents`):**
   - Scans all students to identify those with **0 enrollments** or **fewer than 6 credits**.
   - *Example Prompt:* `"Find at-risk students"` or `"Who has low credits?"`.
4. **🎓 Degree Audit Tool (`auditStudent`):**
   - Generates a full profile audit with total credits earned and transcript status.
   - *Example Prompt:* `"Audit John Doe"` or `"Check standing of Alice"`.
5. **⚡ Direct Action Executor (`executeEnrollment`):**
   - Interprets natural language instructions and executes live database enrollments.
   - *Example Prompt:* `"Enroll Alice in CS101"` or `"Register John in Data Structures"`.
6. **🔐 Transcript Linker (`transcriptLookup`):**
   - Generates instant direct download links to verified PDF transcripts.
   - *Example Prompt:* `"Get transcript for Alice"`.

#### 🛡️ Dual-Mode Architecture (Demo-Safe):
- **Local Deterministic NLP Mode (Default):** Runs 100% offline with zero external API dependencies. Guaranteed to never fail during college evaluations even if internet drops.
- **Live Generative LLM Mode (Optional):** Add `ai.gemini.api-key=YOUR_KEY` in `application.properties` to enable Google Gemini reasoning with real-time database context.

---

### C. Core Academic Administration

- **Students Management:** Add, update, view, and safely delete students with server-side validations (`@NotBlank`, `@Email`, `@Min`, `@Max`).
- **Course Catalog:** Create courses with code, title, department, and credit weights (1–10 credits).
- **Enrollment Registry:** Connect students to courses with unique constraint enforcement (prevents duplicate enrollments).
- **Referential Integrity:** Enforces that a student or course cannot be deleted while active enrollments exist.

---

## 🗄️ Database Schema & Entities

The SQLite database (`data/campus_connect.db`) is automatically managed by Spring Data JPA / Hibernate:

| Table | Columns | Constraints |
|---|---|---|
| `students` | `id` (PK), `name`, `email`, `department`, `semester` | `email` is UNIQUE |
| `courses` | `id` (PK), `code`, `title`, `credits`, `department` | `code` is UNIQUE |
| `enrollments` | `id` (PK), `student_id` (FK), `course_id` (FK), `enrolled_on` | UNIQUE(`student_id`, `course_id`) |
| `transcript_credentials` | `id` (PK), `credential_id`, `student_id` (FK), `document_hash`, `total_credits`, `total_courses`, `issued_at`, `status` | `credential_id` is UNIQUE |

---

## 🛣️ Complete Route & Endpoint Reference

| Method | Route | Description |
|---|---|---|
| `GET` | `/` | Main Dashboard with metrics & quick actions |
| `GET` | `/students` | Student directory list |
| `GET` | `/students/new` | Create student form |
| `POST` | `/students/save` | Save new or updated student |
| `GET` | `/students/edit/{id}` | Edit student profile |
| `POST` | `/students/delete/{id}` | Delete student (with enrollment check) |
| `GET` | `/students/{id}/transcript` | **Download/Stream official verified PDF transcript** |
| `GET` | `/courses` | Course catalog grid |
| `GET` | `/courses/new` | Create course form |
| `POST` | `/courses/save` | Save new or updated course |
| `GET` | `/courses/edit/{id}` | Edit course details |
| `POST` | `/courses/delete/{id}` | Delete course |
| `GET` | `/enrollments` | Enrollment form & active registers |
| `POST` | `/enrollments/save` | Create a new student-course enrollment |
| `POST` | `/enrollments/delete/{id}` | Remove an enrollment |
| `GET` | `/verify` | **Public Credential Verification Portal** |
| `POST` | `/verify/search` | Process search form for Credential ID |
| `GET` | `/verify/{credentialId}` | **Live verification result page (QR scan destination)** |
| `GET` | `/copilot` | **Dedicated CampusCopilot AI Agent workspace** |
| `POST` | `/api/agent/chat` | **REST endpoint for AI Agent queries & action execution** |

---

## 🚀 How to Run the Project

### Requirements:
- **Java JDK 17** or higher
- **Maven 3.9+** (or use the included `run.bat` / IDE runner)

### Method 1: Using the provided launcher
Double-click `run.bat` in the project root:
```bat
run.bat
```

### Method 2: Using Maven Command Line
```powershell
cd CampusConnect
mvn spring-boot:run
```

### Method 3: In IntelliJ IDEA / Eclipse / VS Code
1. Open the `CampusConnect` folder as a Maven project.
2. Locate `src/main/java/com/campusconnect/CampusConnectApplication.java`.
3. Right-click and select **Run 'CampusConnectApplication'**.
4. Open your browser: **`http://localhost:8080`**.

---

## 🎤 Step-by-Step Viva / Presentation Demo Guide

If presenting to a professor, recruiter, or evaluator, follow this 3-minute winning flow:

1. **Step 1: Dashboard Overview (30 seconds)**
   - Show the clean modern UI. Mention it uses Spring Boot 3.5.5, Thymeleaf, and local SQLite (zero database installation required).
2. **Step 2: Show Student Records & Enrollments (30 seconds)**
   - Open `/students` and `/courses`. Show how students enroll into subjects with strict validation.
3. **Step 3: The Star Feature – Tamper-Proof Transcript (60 seconds)**
   - Click **`📄 Transcript`** next to any student.
   - Point out the generated PDF: student details, enrolled courses table, credit sum, and the **SHA-256 fingerprint**.
   - **Hand your phone to the evaluator or scan the QR code on your phone screen live!**
   - The phone opens the verified portal showing the green **`OFFICIALLY VERIFIED & AUTHENTIC`** badge!
4. **Step 4: The CampusCopilot AI Agent (60 seconds)**
   - Click the purple **`✦ Copilot AI`** floating button in the bottom right corner.
   - Click **`🎯 Course Advice`** to see personalized course recommendations for a student.
   - Click **`⚠️ At-Risk Audit`** to show how the system detects students with low credit loads.
   - Type: *"Enroll [Student] in [Course]"* to demonstrate that the agent doesn't just chat, but **executes live database actions**.

---

## 💬 Frequently Asked Questions (Viva Q&A)

### Q1: Why use SQLite instead of MySQL or PostgreSQL?
> **Answer:** SQLite is serverless and zero-configuration. The database is stored directly inside `data/campus_connect.db`. This makes the project 100% portable—anyone can clone the repository and run it immediately without setting up external database servers or credentials.

### Q2: How does the QR verification prevent transcript forgery?
> **Answer:** The QR code does not just encode static text; it encodes a URL with a unique Credential ID pointing to our verification server. When scanned, the server queries the database and verifies the record's **SHA-256 hash**. If someone edits the PDF or alters their grades, the hash won't match, or searching an unauthorized ID will result in an "Unverified / Record Not Found" warning.

### Q3: How can a phone scan the QR code if the server is running on `localhost`?
> **Answer:** In `TranscriptController.java`, we implemented automatic LAN IP resolution (`NetworkInterface`). When a transcript is requested, the application detects the host machine's Wi-Fi/LAN IPv4 address (e.g. `192.168.1.35`) and embeds that into the QR code instead of `localhost`. As long as the phone and PC are on the same Wi-Fi, the phone reaches the verification page seamlessly.

### Q4: How does the CampusCopilot AI Agent work without an internet connection?
> **Answer:** The agent uses a **Dual-Mode Architecture**. By default, it runs on an internal semantic pattern & tool execution engine (`AiAgentService.java`) that directly queries repositories and computes recommendations deterministically. If an internet connection and Gemini API key are provided, it upgrades to live LLM mode. This guarantees the demo never crashes during an evaluation.

### Q5: What design pattern does this project use?
> **Answer:** It uses the **MVC (Model-View-Controller)** pattern combined with a **Layered Service-Repository Architecture**. It also implements the **Action/Tool Calling Pattern** in the AI service and the **Factory Pattern** for document and QR generation.

---

© 2026 **CampusConnect** – Designed and built for next-generation academic experiences.
