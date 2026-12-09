# Smart Hospital Appointment Management System

A console-based Java mini project implementing the three modules in the supplied assessment PDF.

## Requirements
- JDK 21 or later
- No external libraries or database; this is a Core Java, in-memory application.

## Run from the project directory

### Windows (PowerShell / CMD)
```bash
javac -d out src/HospitalAppointmentSystem.java
java -cp out HospitalAppointmentSystem
```

### Linux / macOS
```bash
mkdir -p out
javac -d out src/HospitalAppointmentSystem.java
java -cp out HospitalAppointmentSystem
```

## Features

### Module 1 — Doctor & Patient Management
- Display predefined doctors.
- Search by specialization.
- Search patients by ID.
- Filter doctors with fee above Rs.600.
- Sort doctors by fee.
- Uses `List.of`, `Map.of`, records, lambdas, `Predicate`, `Consumer`, `Optional`, Stream API and method references.

### Module 2 — Appointment Booking & Management
- Book using patient ID and doctor ID.
- Fee is taken from the selected doctor's record.
- Search/display/cancel appointments.
- Display today's appointments.
- Prevents two active bookings for the same doctor, date and time.
- Invalid IDs are handled using `Optional`.
- Uses `LocalDate`, `LocalTime`, records, switch expressions, sealed interfaces and pattern matching.

### Module 3 — Analytics & Async Report
- Calculates total, booked and cancelled appointments.
- Calculates revenue from BOOKED appointments only.
- Groups appointments by doctor and identifies the busiest doctor.
- Generates statistics and revenue concurrently with `CompletableFuture`.
- Demonstrates `thenApply`, `thenAccept`, `Callable`, `Future` and `ExecutorService`.

## Demo data and assumptions
The assessment PDF supplies five doctor records but does not specify patient records. Five sample patients are included (IDs 201–205) so search and booking can be tested. Four demo appointments are seeded on startup so the reports have data immediately. Remove `seedDemoAppointments();` from `main` if you want to start with no appointments.

Appointments are stored in memory. All data resets when the application exits; persistence/database storage was not part of the supplied Core Java requirements.

## Suggested test flow
1. Choose `1` to display doctors.
2. Choose `3`, enter patient ID `201`.
3. Choose `4`, enter patient ID `201`, doctor ID `101`, a date and time.
4. Repeat the same doctor/date/time to verify duplicate prevention.
5. Choose `5` to display appointments.
6. Choose `6` and enter an appointment ID.
7. Choose `7` to cancel a booked appointment.
8. Choose `8` to display today's appointments.
9. Choose `9` and `10` to compare synchronous and asynchronous reports.

## Assessment coverage notes
The PDF's menu has 11 options, but its Module 1 requirements also explicitly ask to filter doctors above Rs.600 and sort doctors by fee. Both are exposed as additional menu options 12 and 13 so every functional requirement is directly testable.
