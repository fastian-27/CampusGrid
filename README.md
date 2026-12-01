# CampusGrid

CampusGrid is a Java Swing desktop application for managing classroom and resource allocation in an academic institution. It handles room bookings, timetable conflicts, and equipment request workflows across three user roles: Admin, Faculty, and Technician.

## Features

- **Role-based dashboards** — Admin (master timetable + equipment approvals), Faculty (class scheduling + equipment requests), Technician (approval dashboard + read-only lab schedule)
- **Conflict-safe booking** — validates room capacity, smartboard availability, and room/instructor/cohort overlaps before confirming a booking
- **Equipment request workflow** — request, approve, reject, and fulfill hardware/AV/software-license requests
- **Schedule change notifications** — observer pattern (`ScheduleEventManager`) notifies UI components when bookings change
- **Reporting** — export the filtered timetable to CSV and PDF
- **Audit logging** — tracks key actions against each user

## Tech Stack

- Java 17
- Java Swing (UI)
- SQLite via JDBC (`org.xerial:sqlite-jdbc:3.46.1.3`)
- OpenPDF (`com.github.librepdf:openpdf:1.3.39`) for PDF report export

## Project Structure

```
src/main/java/com/campusgrid/
├── Main.java              # Entry point (class MainApp)
├── model/                 # User, Booking, Equipment, etc.
├── ui/                    # LoginFrame, DashboardFactory, TimetablePanel, EquipmentWorkflowPanel
├── dao/                   # Database access (AuthDAO, BookingDAO, EquipmentRequestDAO, AuditLogDAO)
├── service/               # ReportExportService (CSV/PDF export)
├── observer/              # ScheduleEventManager / ScheduleObserver
└── db/                    # DatabaseManager (schema init + seed data)
src/main/resources/
└── schema.sql             # SQLite schema
```

## Getting Started

1. Clone the repo and open it in IntelliJ IDEA (or your preferred IDE).
2. Add the two dependencies above to your classpath (the project currently has no `pom.xml`/`build.gradle` — add them as external libraries, or set up Maven with these two dependencies).
3. Run `Main.java` (class `MainApp`). This initializes the SQLite database (`campusgrid.db`), seeds initial data, and launches the login screen.
4. Default login: `admin` / `admin123`

## Database

SQLite schema (`schema.sql`) covers: `users`, `buildings`, `rooms`, `instructors`, `cohorts`, `courses`, `bookings`, `equipment`, `equipment_requests`, and `audit_log`, with indexes for fast room/instructor/cohort conflict checks.
