import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.Collectors;

/**
 * Smart Hospital Appointment Management System
 * Core Java console application. Requires Java 21+.
 *
 * Compile: javac -d out src/HospitalAppointmentSystem.java
 * Run:     java -cp out HospitalAppointmentSystem
 */
public class HospitalAppointmentSystem {

    // ---------- Domain records ----------
    record Doctor(int id, String name, String specialization, double fee) {}
    record Patient(int id, String name, int age, String phone) {}

    record Appointment(
            int id,
            Patient patient,
            Doctor doctor,
            LocalDate date,
            LocalTime time,
            double fee,
            AppointmentStatus status
    ) {
        Appointment withStatus(AppointmentStatus newStatus) {
            return new Appointment(id, patient, doctor, date, time, fee, newStatus);
        }
    }

    enum AppointmentStatus { BOOKED, CANCELLED }

    // Demonstrates sealed interfaces and pattern matching.
    sealed interface BookingResult permits BookingSuccess, BookingFailure {}
    record BookingSuccess(Appointment appointment) implements BookingResult {}
    record BookingFailure(String message) implements BookingResult {}

    // ---------- In-memory data store ----------
    private static final Map<Integer, Doctor> DOCTORS = Map.of(
            101, new Doctor(101, "Dr. Amit", "Cardiologist", 800),
            102, new Doctor(102, "Dr. Priya", "Dermatologist", 600),
            103, new Doctor(103, "Dr. Rahul", "Neurologist", 1000),
            104, new Doctor(104, "Dr. Neha", "Dentist", 500),
            105, new Doctor(105, "Dr. Karan", "Orthopedic", 700)
    );

    // The assessment gives doctor seed data but no patient seed data.
    // These demo patients make patient search and booking testable.
    private static final Map<Integer, Patient> PATIENTS = Map.of(
            201, new Patient(201, "Rahul", 24, "9876543210"),
            202, new Patient(202, "Ananya", 22, "9876501234"),
            203, new Patient(203, "Vikram", 35, "9123456780"),
            204, new Patient(204, "Sneha", 29, "9988776655"),
            205, new Patient(205, "Arjun", 31, "9090909090")
    );

    private static final List<Doctor> DOCTOR_LIST = List.of(
            DOCTORS.get(101), DOCTORS.get(102), DOCTORS.get(103),
            DOCTORS.get(104), DOCTORS.get(105)
    );

    private static final List<Appointment> APPOINTMENTS = new ArrayList<>();
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");
    private static int nextAppointmentId = 5001;

    private static final ExecutorService REPORT_EXECUTOR = Executors.newFixedThreadPool(2);

    public static void main(String[] args) {
        seedDemoAppointments();

        System.out.println("""
                ============================================
                   SMART HOSPITAL APPOINTMENT MANAGEMENT
                ============================================
                """);

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> displayAllDoctors();
                case 2 -> searchDoctorBySpecialization();
                case 3 -> searchPatientById();
                case 4 -> bookAppointment();
                case 5 -> displayAllAppointments();
                case 6 -> searchAppointmentById();
                case 7 -> cancelAppointment();
                case 8 -> displayTodaysAppointments();
                case 9 -> generateHospitalReport();
                case 10 -> generateAsyncReport();
                case 11 -> {
                    running = false;
                    System.out.println("Thank you for using the Hospital Appointment System!");
                }
                case 12 -> filterDoctorsAbove600();
                case 13 -> sortDoctorsByFee();
                default -> System.out.println("Invalid choice. Please select 1-13.");
            }
            System.out.println();
        }

        REPORT_EXECUTOR.shutdown();
        try {
            if (!REPORT_EXECUTOR.awaitTermination(3, TimeUnit.SECONDS)) {
                REPORT_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException e) {
            REPORT_EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
        SCANNER.close();
    }

    private static void printMenu() {
        System.out.println("""
                1.  Display All Doctors
                2.  Search Doctor By Specialization
                3.  Search Patient By ID
                4.  Book Appointment
                5.  Display All Appointments
                6.  Search Appointment By ID
                7.  Cancel Appointment
                8.  Display Today's Appointments
                9.  Generate Hospital Report
                10. Generate Async Report
                11. Exit
                12. Filter Doctors With Fee Above Rs.600
                13. Sort Doctors By Consultation Fee
                """);
    }

    // ---------- Module 1: Doctor and Patient Management ----------

    private static void displayAllDoctors() {
        System.out.println("\n---------------- ALL DOCTORS ----------------");
        Supplier<List<Doctor>> doctorSupplier = () -> DOCTOR_LIST;
        Function<Doctor, String> doctorFormatter = d -> String.format(
                "ID: %d | %-12s | %-15s | Fee: Rs.%.2f",
                d.id(), d.name(), d.specialization(), d.fee());
        Consumer<String> printer = System.out::println;
        doctorSupplier.get().stream().map(doctorFormatter).forEach(printer);
    }

    private static void searchDoctorBySpecialization() {
        String specialization = readNonBlank("Enter specialization: ");
        Predicate<Doctor> matches = d ->
                d.specialization().equalsIgnoreCase(specialization);

        List<Doctor> result = DOCTOR_LIST.stream()
                .filter(matches)
                .toList();

        if (result.isEmpty()) {
            System.out.println("No doctor found for specialization: " + specialization);
        } else {
            result.forEach(HospitalAppointmentSystem::printDoctor);
        }
    }

    private static void searchPatientById() {
        int id = readInt("Enter Patient ID: ");
        Optional.ofNullable(PATIENTS.get(id))
                .ifPresentOrElse(
                        HospitalAppointmentSystem::printPatient,
                        () -> System.out.println("Patient not found. ID: " + id)
                );
    }

    private static void filterDoctorsAbove600() {
        System.out.println("\nDoctors with consultation fees above Rs.600:");
        DOCTOR_LIST.stream()
                .filter(d -> d.fee() > 600)
                .forEach(HospitalAppointmentSystem::printDoctor);
    }

    private static void sortDoctorsByFee() {
        System.out.println("\nDoctors sorted by consultation fee (low to high):");
        DOCTOR_LIST.stream()
                .sorted(Comparator.comparingDouble(Doctor::fee))
                .forEach(HospitalAppointmentSystem::printDoctor);
    }

    private static void printDoctor(Doctor d) {
        System.out.printf("%d | %s | %s | Rs.%.2f%n",
                d.id(), d.name(), d.specialization(), d.fee());
    }

    private static void printPatient(Patient p) {
        System.out.printf("Patient ID: %d | Name: %s | Age: %d | Phone: %s%n",
                p.id(), p.name(), p.age(), p.phone());
    }

    // ---------- Module 2: Appointment Booking and Management ----------

    private static void bookAppointment() {
        System.out.println("\n========== BOOK APPOINTMENT ==========");
        int patientId = readInt("Enter Patient ID: ");
        int doctorId = readInt("Enter Doctor ID: ");

        Optional<Patient> patient = Optional.ofNullable(PATIENTS.get(patientId));
        Optional<Doctor> doctor = Optional.ofNullable(DOCTORS.get(doctorId));

        if (patient.isEmpty()) {
            System.out.println("Booking failed: Invalid Patient ID.");
            return;
        }
        if (doctor.isEmpty()) {
            System.out.println("Booking failed: Invalid Doctor ID.");
            return;
        }

        LocalDate date = readDate("Enter Date (yyyy-MM-dd): ");
        LocalTime time = readTime("Enter Time (HH:mm, 24-hour): ");

        BookingResult result = createBooking(patient.get(), doctor.get(), date, time);

        // Pattern matching with sealed result types.
        if (result instanceof BookingSuccess success) {
            printBookingConfirmation(success.appointment());
        } else if (result instanceof BookingFailure failure) {
            System.out.println("Booking failed: " + failure.message());
        }
    }

    private static BookingResult createBooking(
            Patient patient, Doctor doctor, LocalDate date, LocalTime time) {

        boolean duplicate = APPOINTMENTS.stream().anyMatch(a ->
                a.status() == AppointmentStatus.BOOKED
                        && a.doctor().id() == doctor.id()
                        && a.date().equals(date)
                        && a.time().equals(time));

        if (duplicate) {
            return new BookingFailure(
                    "This doctor already has a booked appointment at that date and time.");
        }

        // A cancelled slot can be booked again; only BOOKED appointments block a slot.
        Appointment appointment = new Appointment(
                nextAppointmentId++, patient, doctor, date, time,
                doctor.fee(), AppointmentStatus.BOOKED);

        APPOINTMENTS.add(appointment);
        return new BookingSuccess(appointment);
    }

    private static void printBookingConfirmation(Appointment a) {
        System.out.println("""

                ========== CONFIRMATION ==========
                """);
        System.out.println("Appointment ID : " + a.id());
        System.out.println("Patient Name   : " + a.patient().name());
        System.out.println("Doctor Name    : " + a.doctor().name());
        System.out.println("Appointment    : " + a.date().format(DATE_FORMAT));
        System.out.println("Time           : " + a.time().format(TIME_FORMAT));
        System.out.printf("Consultation Fee: Rs.%.2f%n", a.fee());
        System.out.println("Status         : " + a.status());
        System.out.println("\nAppointment booked successfully!");
    }

    private static void displayAllAppointments() {
        System.out.println("\n---------------- ALL APPOINTMENTS ----------------");
        if (APPOINTMENTS.isEmpty()) {
            System.out.println("No appointments available.");
            return;
        }
        APPOINTMENTS.stream()
                .sorted(Comparator.comparing(Appointment::date)
                        .thenComparing(Appointment::time))
                .forEach(HospitalAppointmentSystem::printAppointment);
    }

    private static void searchAppointmentById() {
        int id = readInt("Enter Appointment ID: ");
        APPOINTMENTS.stream()
                .filter(a -> a.id() == id)
                .findFirst()
                .ifPresentOrElse(
                        HospitalAppointmentSystem::printAppointment,
                        () -> System.out.println("Appointment not found.")
                );
    }

    private static void cancelAppointment() {
        int id = readInt("Enter Appointment ID to cancel: ");
        OptionalInt index = java.util.stream.IntStream.range(0, APPOINTMENTS.size())
                .filter(i -> APPOINTMENTS.get(i).id() == id)
                .filter(i -> APPOINTMENTS.get(i).status() == AppointmentStatus.BOOKED)
                .findFirst();

        if (index.isEmpty()) {
            System.out.println("No active booked appointment found with ID " + id + ".");
            return;
        }

        int i = index.getAsInt();
        Appointment cancelled = APPOINTMENTS.get(i)
                .withStatus(AppointmentStatus.CANCELLED);
        APPOINTMENTS.set(i, cancelled);
        System.out.println("Appointment " + id + " cancelled successfully.");
    }

    private static void displayTodaysAppointments() {
        LocalDate today = LocalDate.now();
        List<Appointment> todays = APPOINTMENTS.stream()
                .filter(a -> a.date().equals(today))
                .sorted(Comparator.comparing(Appointment::time))
                .toList();

        System.out.println("\nAppointments for today (" + today.format(DATE_FORMAT) + "):");
        if (todays.isEmpty()) {
            System.out.println("No appointments scheduled for today.");
        } else {
            todays.forEach(HospitalAppointmentSystem::printAppointment);
        }
    }

    private static void printAppointment(Appointment a) {
        System.out.printf(
                "Appointment ID: %d | Patient: %-10s | Doctor: %-10s | Date: %s | Time: %s | Fee: Rs.%.2f | Status: %s%n",
                a.id(), a.patient().name(), a.doctor().name(),
                a.date().format(DATE_FORMAT), a.time().format(TIME_FORMAT),
                a.fee(), a.status());
    }

    // ---------- Module 3: Analytics and Async Report ----------

    private static void generateHospitalReport() {
        ReportData report = calculateReportData();
        printReport(report);
    }

    private static ReportData calculateReportData() {
        long total = APPOINTMENTS.size();
        long booked = APPOINTMENTS.stream()
                .filter(a -> a.status() == AppointmentStatus.BOOKED).count();
        long cancelled = APPOINTMENTS.stream()
                .filter(a -> a.status() == AppointmentStatus.CANCELLED).count();

        double revenue = APPOINTMENTS.stream()
                .filter(a -> a.status() == AppointmentStatus.BOOKED)
                .mapToDouble(Appointment::fee)
                .sum();

        Map<String, Long> doctorCounts = APPOINTMENTS.stream()
                .collect(Collectors.groupingBy(
                        a -> a.doctor().name(),
                        TreeMap::new,
                        Collectors.counting()));

        Optional<Map.Entry<String, Long>> topDoctor = doctorCounts.entrySet()
                .stream()
                .max(Map.Entry.comparingByValue());

        return new ReportData(total, booked, cancelled, revenue, doctorCounts, topDoctor);
    }

    private record ReportData(
            long total, long booked, long cancelled, double revenue,
            Map<String, Long> doctorCounts,
            Optional<Map.Entry<String, Long>> topDoctor) {}

    private static void printReport(ReportData r) {
        System.out.println("""

                ========== HOSPITAL REPORT ==========
                """);
        System.out.println("Total Appointments     : " + r.total());
        System.out.println("Booked Appointments    : " + r.booked());
        System.out.println("Cancelled Appointments : " + r.cancelled());
        System.out.printf("Total Revenue          : Rs.%.2f%n", r.revenue());
        System.out.println("\nDoctor Wise Appointments:");
        if (r.doctorCounts().isEmpty()) {
            System.out.println("No appointment data available.");
        } else {
            r.doctorCounts().forEach((name, count) ->
                    System.out.printf("%-15s : %d%n", name, count));
        }
        r.topDoctor().ifPresentOrElse(
                e -> System.out.println("\nHighest appointments: " + e.getKey()
                        + " (" + e.getValue() + ")"),
                () -> System.out.println("\nHighest appointments: Not available")
        );
        System.out.println("\nReport Generated Successfully!");
    }

    private static void generateAsyncReport() {
        System.out.println("\nGenerating asynchronous hospital report...");

        // Two independent asynchronous tasks: appointment statistics and revenue.
        CompletableFuture<ReportStats> statsFuture = CompletableFuture.supplyAsync(() -> {
            long total = APPOINTMENTS.size();
            long booked = APPOINTMENTS.stream()
                    .filter(a -> a.status() == AppointmentStatus.BOOKED).count();
            long cancelled = APPOINTMENTS.stream()
                    .filter(a -> a.status() == AppointmentStatus.CANCELLED).count();
            Map<String, Long> byDoctor = APPOINTMENTS.stream()
                    .collect(Collectors.groupingBy(a -> a.doctor().name(),
                            TreeMap::new, Collectors.counting()));
            return new ReportStats(total, booked, cancelled, byDoctor);
        }, REPORT_EXECUTOR);

        CompletableFuture<Double> revenueFuture = CompletableFuture.supplyAsync(() ->
                APPOINTMENTS.stream()
                        .filter(a -> a.status() == AppointmentStatus.BOOKED)
                        .mapToDouble(Appointment::fee)
                        .sum(), REPORT_EXECUTOR);

        CompletableFuture<String> reportFuture = statsFuture.thenCombine(
                revenueFuture,
                (stats, revenue) -> formatAsyncReport(stats, revenue)
        );

        // thenApply transforms the result; thenAccept consumes/displays it.
        reportFuture.thenApply(String::toUpperCase)
                .thenAccept(System.out::println)
                .join();

        // Callable and Future demonstration, as required by the assessment.
        Callable<Long> countTask = () -> APPOINTMENTS.stream()
                .filter(a -> a.status() == AppointmentStatus.BOOKED).count();
        Future<Long> bookedCountFuture = REPORT_EXECUTOR.submit(countTask);
        try {
            System.out.println("\nCallable/Future check - active bookings: "
                    + bookedCountFuture.get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Report interrupted.");
        } catch (ExecutionException e) {
            System.out.println("Could not calculate booked count: " + e.getCause());
        }
    }

    private record ReportStats(
            long total, long booked, long cancelled, Map<String, Long> byDoctor) {}

    private static String formatAsyncReport(ReportStats s, double revenue) {
        StringBuilder out = new StringBuilder();
        out.append("\n========== ASYNC HOSPITAL REPORT ==========\n");
        out.append("Total appointments: ").append(s.total()).append('\n');
        out.append("Booked appointments: ").append(s.booked()).append('\n');
        out.append("Cancelled appointments: ").append(s.cancelled()).append('\n');
        out.append(String.format(Locale.ROOT, "Total revenue: Rs.%.2f%n", revenue));
        out.append("Doctor-wise appointments:\n");
        if (s.byDoctor().isEmpty()) {
            out.append("No appointment data available.\n");
        } else {
            s.byDoctor().forEach((doctor, count) ->
                    out.append(doctor).append(": ").append(count).append('\n'));
        }
        return out.toString();
    }

    // ---------- Input utilities and demo data ----------

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().strip();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static String readNonBlank(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = SCANNER.nextLine().strip();
            if (!value.isBlank()) return value;
            System.out.println("Value cannot be blank.");
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalDate.parse(SCANNER.nextLine().strip());
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use yyyy-MM-dd, for example 2026-12-10.");
            }
        }
    }

    private static LocalTime readTime(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalTime.parse(SCANNER.nextLine().strip());
            } catch (DateTimeParseException e) {
                System.out.println("Invalid time. Use 24-hour HH:mm, for example 10:30.");
            }
        }
    }

    private static void seedDemoAppointments() {
        // Optional demo appointments are useful for immediately testing analytics.
        // Remove this method call in main() if you want a completely empty system.
        APPOINTMENTS.add(new Appointment(5001, PATIENTS.get(201), DOCTORS.get(101),
                LocalDate.now(), LocalTime.of(10, 0), 800, AppointmentStatus.BOOKED));
        APPOINTMENTS.add(new Appointment(5002, PATIENTS.get(202), DOCTORS.get(102),
                LocalDate.now(), LocalTime.of(11, 0), 600, AppointmentStatus.BOOKED));
        APPOINTMENTS.add(new Appointment(5003, PATIENTS.get(203), DOCTORS.get(103),
                LocalDate.now().plusDays(1), LocalTime.of(12, 0), 1000, AppointmentStatus.BOOKED));
        APPOINTMENTS.add(new Appointment(5004, PATIENTS.get(204), DOCTORS.get(101),
                LocalDate.now().plusDays(1), LocalTime.of(10, 30), 800, AppointmentStatus.CANCELLED));
        nextAppointmentId = 5005;
    }
}
