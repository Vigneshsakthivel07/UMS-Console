import com.university.dao.AcademicDAO;
import com.university.dao.AccountantDAO;
import com.university.dao.StudentDAO;
import com.university.dao.UserDAO;
import com.university.dao.impl.AcademicDAOImpl;
import com.university.dao.impl.AccountantDAOImpl;
import com.university.dao.impl.StudentDAOImpl;
import com.university.dao.impl.UserDAOImpl;
import com.university.enums.AttendanceStatus;
import com.university.enums.EnrollmentStatus;
import com.university.enums.UserRole;
import com.university.model.AccountSession;
import com.university.model.AttendanceEntry;
import com.university.model.Course;
import com.university.model.Department;
import com.university.model.Enrollment;
import com.university.model.ExamResult;
import com.university.model.Examination;
import com.university.model.FacultyProfile;
import com.university.model.FeeInvoice;
import com.university.model.Payment;
import com.university.model.PaymentRefund;
import com.university.model.Student;
import com.university.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.io.Console;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class UniversityApplication {

    private static final StudentDAO STUDENTS = new StudentDAOImpl();
    private static final AccountantDAO ACCOUNTING = new AccountantDAOImpl();
    private static final AcademicDAO ACADEMICS = new AcademicDAOImpl();
    private static final UserDAO USERS = new UserDAOImpl();
    private static final Scanner INPUT = new Scanner(System.in);

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("connection-test")) {
            testConnection();
            return;
        }

        try {
            int migratedPasswords = USERS.migrateLegacyPasswordHashes();
            if (migratedPasswords > 0) {
                System.out.println("Migrated " + migratedPasswords + " legacy account(s).");
            }
            if (!USERS.hasActiveAdmin()) {
                System.out.println("No active administrator exists. Create the initial admin account.");
                USERS.createFirstAdmin(readLine("Admin username"), readPassword("Admin password"));
                System.out.println("Administrator account created.");
            }

            AccountSession session = authenticate();
            if (session == null) return;
            System.out.println("Signed in as " + session.username() + " (" + session.role() + ").");

            switch (session.role()) {
                case ADMIN -> administratorMenu(session);
                case ACCOUNTANT -> accountantMenu(session);
                case FACULTY -> facultyMenu(session);
                case STUDENT -> studentMenu(session);
            }
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static AccountSession authenticate() throws SQLException {
        while (true) {
            String username = readLine("Username");
            String password = readPassword("Password");
            Optional<AccountSession> session = USERS.authenticate(username, password);
            if (session.isPresent()) return session.get();
            System.out.println("Invalid username or password.");
            if (readLine("Try again? (y/n)").equalsIgnoreCase("n")) return null;
        }
    }

    private static void administratorMenu(AccountSession session) {
        while (true) {
            printMenu();
            switch (readLine("Choose an option")) {
                case "1" -> createStudent();
                case "2" -> listStudents();
                case "3" -> findStudent();
                case "4" -> updateStudent();
                case "5" -> deleteStudent();
                case "6" -> createInvoice();
                case "7" -> listStudentInvoices();
                case "8" -> recordPayment();
                case "9" -> listInvoicePayments();
                case "10" -> refundPayment();
                case "11" -> findPayment();
                case "12" -> academicMenu(true, 0);
                case "13" -> createAccountant();
                case "14" -> createAdmin();
                case "15" -> listAccounts();
                case "16" -> setAccountActive(session);
                case "17" -> migrateLegacyPasswords();
                case "18" -> listRefunds();
                case "19" -> changePassword(session);
                case "0" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n================================");
        System.out.println(" UNIVERSITY MANAGEMENT SYSTEM");
        System.out.println("================================");
        System.out.println("1. Add student");
        System.out.println("2. List students");
        System.out.println("3. Find student");
        System.out.println("4. Update student");
        System.out.println("5. Delete student");
        System.out.println("6. Create fee invoice");
        System.out.println("7. List student invoices");
        System.out.println("8. Record invoice payment");
        System.out.println("9. List invoice payments");
        System.out.println("10. Refund a payment");
        System.out.println("11. Find payment by transaction reference");
        System.out.println("12. Academic management");
        System.out.println("13. Create accountant account");
        System.out.println("14. Create admin account");
        System.out.println("15. List user accounts");
        System.out.println("16. Activate or deactivate user account");
        System.out.println("17. Migrate legacy password hashes");
        System.out.println("18. View payment refund ledger");
        System.out.println("19. Change my password");
        System.out.println("0. Exit");
    }

    private static void accountantMenu(AccountSession session) {
        while (true) {
            System.out.println("\n--- Accountant Dashboard ---");
            System.out.println("1. Create fee invoice");
            System.out.println("2. List student invoices");
            System.out.println("3. Record payment");
            System.out.println("4. List invoice payments");
            System.out.println("5. Refund payment");
            System.out.println("6. Find payment by transaction reference");
            System.out.println("7. View payment refund ledger");
            System.out.println("8. Change my password");
            System.out.println("0. Exit");
            switch (readLine("Choose an option")) {
                case "1" -> createInvoice();
                case "2" -> listStudentInvoices();
                case "3" -> recordPayment();
                case "4" -> listInvoicePayments();
                case "5" -> refundPayment();
                case "6" -> findPayment();
                case "7" -> listRefunds();
                case "8" -> changePassword(session);
                case "0" -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void studentMenu(AccountSession session) throws SQLException {
        Optional<Student> student = STUDENTS.findByUserId(session.userId());
        if (student.isEmpty()) {
            System.err.println("Student profile is not available for this account.");
            return;
        }
        long studentId = student.get().getStudentId();
        while (true) {
            System.out.println("\n--- Student Dashboard ---");
            System.out.println("1. View profile");
            System.out.println("2. View course enrollments");
            System.out.println("3. View fee invoices");
            System.out.println("4. View attendance");
            System.out.println("5. View exam results");
            System.out.println("6. Change my password");
            System.out.println("0. Exit");
            switch (readLine("Choose an option")) {
                case "1" -> System.out.println(student.get());
                case "2" -> {
                    List<Enrollment> enrollments = ACADEMICS.findEnrollmentsByStudent(studentId);
                    if (enrollments.isEmpty()) System.out.println("No enrollments found.");
                    else enrollments.forEach(System.out::println);
                }
                case "3" -> {
                    List<FeeInvoice> invoices = ACCOUNTING.findInvoicesByStudentId(studentId);
                    if (invoices.isEmpty()) System.out.println("No invoices found.");
                    else invoices.forEach(System.out::println);
                }
                case "4" -> {
                    List<AttendanceEntry> attendance = ACADEMICS.findAttendanceByStudent(studentId);
                    if (attendance.isEmpty()) System.out.println("No attendance records found.");
                    else attendance.forEach(System.out::println);
                }
                case "5" -> {
                    List<ExamResult> results = ACADEMICS.findResultsByStudent(studentId);
                    if (results.isEmpty()) System.out.println("No examination results found.");
                    else results.forEach(System.out::println);
                }
                case "6" -> changePassword(session);
                case "0" -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void facultyMenu(AccountSession session) throws SQLException {
        FacultyProfile faculty = ACADEMICS.findFacultyByUserId(session.userId());
        while (true) {
            System.out.println("\n--- Faculty Dashboard ---");
            System.out.println("1. Academic management");
            System.out.println("2. Change my password");
            System.out.println("0. Exit");
            switch (readLine("Choose an option")) {
                case "1" -> academicMenu(false, faculty.facultyId());
                case "2" -> changePassword(session);
                case "0" -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void changePassword(AccountSession session) {
        changePassword(session.userId());
    }

    private static void changePassword(long userId) {
        try {
            String newPassword = readPassword("New password");
            String confirmation = readPassword("Confirm new password");
            if (!newPassword.equals(confirmation)) {
                System.out.println("Passwords do not match.");
                return;
            }
            USERS.changePassword(userId, readPassword("Current password"), newPassword);
            System.out.println("Password changed.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createAccountant() {
        try {
            USERS.createAccountantAccount(
                    readLine("Username"), readPassword("Password"));
            System.out.println("Accountant account created.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createAdmin() {
        try {
            USERS.createAdminAccount(readLine("Username"), readPassword("Password"));
            System.out.println("Administrator account created.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listAccounts() {
        try {
            List<AccountSession> accounts = USERS.findAllAccounts();
            if (accounts.isEmpty()) System.out.println("No user accounts found.");
            else accounts.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void setAccountActive(AccountSession session) {
        try {
            long userId = readLong("User ID");
            if (userId == session.userId()) {
                System.out.println("You cannot deactivate your own account.");
                return;
            }
            boolean active = readLine("Set active? (y/n)").equalsIgnoreCase("y");
            USERS.setAccountActive(userId, active);
            System.out.println("Account status updated.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void migrateLegacyPasswords() {
        if (!readLine("Hash legacy passwords and disable placeholder accounts? (y/n)")
                .equalsIgnoreCase("y")) {
            System.out.println("Password migration cancelled.");
            return;
        }
        try {
            int migrated = USERS.migrateLegacyPasswordHashes();
            System.out.println("Migrated " + migrated + " legacy account(s).");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createStudent() {
        try {
            Student student = new Student();
            student.setUsername(readLine("Username"));
            student.setPasswordHash(readPassword("Password"));
            student.setRegisterNumber(readLine("Register number"));
            student.setFullName(readLine("Full name"));
            student.setEmail(readLine("Email"));
            student.setPhone(readLine("Phone"));
            student.setDepartment(readLine("Department"));
            student.setAcademicYear(readInt("Academic year (1-6)", 1, 6));
            student.setActive(true);
            if (STUDENTS.save(student)) {
                System.out.println("Student created. ID: " + student.getStudentId());
            }
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listStudents() {
        try {
            List<Student> students = STUDENTS.findAll();
            if (students.isEmpty()) System.out.println("No students found.");
            else students.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void findStudent() {
        try {
            long id = readLong("Student ID");
            Optional<Student> student = STUDENTS.findById(id);
            student.ifPresentOrElse(
                    System.out::println,
                    () -> System.out.println("Student not found."));
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void updateStudent() {
        try {
            long id = readLong("Student ID");
            Optional<Student> found = STUDENTS.findById(id);
            if (found.isEmpty()) {
                System.out.println("Student not found.");
                return;
            }
            Student student = found.get();
            student.setFullName(readLine("Full name [" + student.getFullName() + "]"));
            student.setEmail(readLine("Email [" + student.getEmail() + "]"));
            student.setPhone(readLine("Phone [" + student.getPhone() + "]"));
            student.setDepartment(readLine("Department [" + student.getDepartment() + "]"));
            student.setAcademicYear(readInt("Academic year", 1, 6));
            if (STUDENTS.update(student)) System.out.println("Student updated.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void deleteStudent() {
        try {
            long id = readLong("Student ID");
            if (STUDENTS.deleteById(id)) System.out.println("Student deleted.");
            else System.out.println("Student not found.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createInvoice() {
        try {
            FeeInvoice invoice = new FeeInvoice(
                    readLine("Invoice number"),
                    readLong("Student ID"),
                    readAmount("Total amount"),
                    readDate("Due date (YYYY-MM-DD)"));
            ACCOUNTING.createInvoice(invoice);
            System.out.println("Invoice created: " + invoice);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listStudentInvoices() {
        try {
            List<FeeInvoice> invoices =
                    ACCOUNTING.findInvoicesByStudentId(readLong("Student ID"));
            if (invoices.isEmpty()) System.out.println("No invoices found.");
            else invoices.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void recordPayment() {
        try {
            Payment payment = new Payment(
                    readLong("Invoice ID"),
                    readLine("Transaction reference"),
                    readAmount("Payment amount"),
                    readLine("Payment method"));
            ACCOUNTING.recordPayment(payment);
            System.out.println("Payment recorded: " + payment);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listInvoicePayments() {
        try {
            List<Payment> payments =
                    ACCOUNTING.findPaymentsByInvoiceId(readLong("Invoice ID"));
            if (payments.isEmpty()) System.out.println("No payments found.");
            else payments.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void refundPayment() {
        try {
            Payment payment = ACCOUNTING.refundPayment(
                    readLong("Payment ID"), readAmount("Refund amount"),
                    readLine("Refund reason"));
            System.out.println("Refund recorded: " + payment);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listRefunds() {
        try {
            List<PaymentRefund> refunds =
                    ACCOUNTING.findRefundsByPaymentId(readLong("Payment ID"));
            if (refunds.isEmpty()) System.out.println("No refunds found.");
            else refunds.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void findPayment() {
        try {
            Optional<Payment> payment = ACCOUNTING.findPaymentByTransactionReference(
                    readLine("Transaction reference"));
            payment.ifPresentOrElse(
                    System.out::println,
                    () -> System.out.println("Payment not found."));
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void academicMenu(boolean administrator, long facultyId) {
        while (true) {
            System.out.println("\n--- Academic Management ---");
            if (administrator) {
                System.out.println("1. Create department");
                System.out.println("2. Edit department");
                System.out.println("3. Add faculty member");
                System.out.println("4. List faculty");
                System.out.println("5. Create course");
                System.out.println("6. List courses");
                System.out.println("7. Enroll student in course");
                System.out.println("8. List student enrollments");
                System.out.println("9. Change enrollment status");
                System.out.println("17. Change course active status");
                System.out.println("20. Edit faculty profile");
                System.out.println("21. Assign course faculty");
            } else System.out.println("6. List assigned courses");
            System.out.println("10. Mark attendance");
            System.out.println("11. List enrollment attendance");
            System.out.println("12. Create examination");
            System.out.println("13. List course examinations");
            System.out.println("14. Record exam result");
            System.out.println("15. List examination results");
            System.out.println("16. Publish examination");
            System.out.println("18. List course enrollments");
            if (administrator) System.out.println("19. List departments");
            System.out.println("0. Back");
            switch (readLine("Choose an option")) {
                case "1" -> { if (administrator) createDepartment(); else denyAccess(); }
                case "2" -> { if (administrator) updateDepartment(); else denyAccess(); }
                case "3" -> { if (administrator) createFaculty(); else denyAccess(); }
                case "4" -> { if (administrator) listFaculty(); else denyAccess(); }
                case "5" -> { if (administrator) createCourse(); else denyAccess(); }
                case "6" -> { if (administrator) listCourses(); else listFacultyCourses(facultyId); }
                case "7" -> { if (administrator) enrollStudent(); else denyAccess(); }
                case "8" -> { if (administrator) listStudentEnrollments(); else denyAccess(); }
                case "9" -> { if (administrator) changeEnrollmentStatus(); else denyAccess(); }
                case "10" -> markAttendance(administrator, facultyId);
                case "11" -> listAttendance(administrator, facultyId);
                case "12" -> createExamination(administrator, facultyId);
                case "13" -> listExaminations(administrator, facultyId);
                case "14" -> recordExamResult(administrator, facultyId);
                case "15" -> listExamResults(administrator, facultyId);
                case "16" -> publishExamination(administrator, facultyId);
                case "17" -> { if (administrator) setCourseStatus(); else denyAccess(); }
                case "18" -> listCourseEnrollments(administrator, facultyId);
                case "19" -> { if (administrator) listDepartments(); else denyAccess(); }
                case "20" -> { if (administrator) updateFaculty(); else denyAccess(); }
                case "21" -> { if (administrator) assignCourseFaculty(); else denyAccess(); }
                case "0" -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void createDepartment() {
        try {
            Department department = ACADEMICS.createDepartment(
                    readLine("Department name"), readLine("Department code"));
            System.out.println("Department created: " + department);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listDepartments() {
        try {
            List<Department> departments = ACADEMICS.findAllDepartments();
            if (departments.isEmpty()) System.out.println("No departments found.");
            else departments.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void updateDepartment() {
        try {
            long departmentId = readLong("Department ID");
            Department department = ACADEMICS.updateDepartment(
                    departmentId, readLine("New department name"),
                    readLine("New department code"));
            System.out.println("Department updated: " + department);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createFaculty() {
        try {
            FacultyProfile faculty = ACADEMICS.createFaculty(
                    readLine("Username"), readPassword("Password"),
                    readLine("Employee code"), readLine("Full name"),
                    readLine("Email"), readLong("Department ID"));
            System.out.println("Faculty member created: " + faculty);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void updateFaculty() {
        try {
            FacultyProfile faculty = ACADEMICS.updateFaculty(
                    readLong("Faculty ID"), readLine("Employee code"),
                    readLine("Full name"), readLine("Email"),
                    readLong("Department ID"));
            System.out.println("Faculty updated: " + faculty);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void assignCourseFaculty() {
        try {
            long courseId = readLong("Course ID");
            String facultyText = readLine("Faculty ID (blank to unassign)");
            Long facultyId = facultyText.isBlank() ? null : Long.valueOf(facultyText);
            ACADEMICS.assignCourseFaculty(courseId, facultyId);
            System.out.println("Course faculty assignment updated.");
        } catch (SQLException | NumberFormatException e) {
            System.err.println("Unable to assign course: " + e.getMessage());
        }
    }

    private static void listFaculty() {
        try {
            List<FacultyProfile> faculty = ACADEMICS.findAllFaculty();
            if (faculty.isEmpty()) System.out.println("No faculty found.");
            else faculty.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createCourse() {
        try {
            String facultyText = readLine("Faculty ID (blank for unassigned)");
            Long facultyId = facultyText.isBlank() ? null : Long.valueOf(facultyText);
            Course course = ACADEMICS.createCourse(
                    readLine("Course code"), readLine("Course name"),
                    readInt("Credits", 1, Integer.MAX_VALUE),
                    readInt("Maximum enrollment", 1, Integer.MAX_VALUE),
                    facultyId, readLong("Department ID"));
            System.out.println("Course created: " + course);
        } catch (SQLException | NumberFormatException e) {
            System.err.println("Unable to create course: " + e.getMessage());
        }
    }

    private static void listCourses() {
        try {
            List<Course> courses = ACADEMICS.findAllCourses();
            if (courses.isEmpty()) System.out.println("No courses found.");
            else courses.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listFacultyCourses(long facultyId) {
        try {
            List<Course> courses = ACADEMICS.findAllCourses().stream()
                    .filter(course -> course.facultyId() != null
                            && course.facultyId() == facultyId)
                    .toList();
            if (courses.isEmpty()) System.out.println("No assigned courses found.");
            else courses.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void setCourseStatus() {
        try {
            long courseId = readLong("Course ID");
            boolean active = readLine("Set active? (y/n)").equalsIgnoreCase("y");
            ACADEMICS.setCourseStatus(courseId, active);
            System.out.println("Course status updated.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void enrollStudent() {
        try {
            Enrollment enrollment = ACADEMICS.enrollStudent(
                    readLong("Student ID"), readLong("Course ID"),
                    readDate("Enrollment date (YYYY-MM-DD)"));
            System.out.println("Enrollment saved: " + enrollment);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listStudentEnrollments() {
        try {
            List<Enrollment> enrollments =
                    ACADEMICS.findEnrollmentsByStudent(readLong("Student ID"));
            if (enrollments.isEmpty()) System.out.println("No enrollments found.");
            else enrollments.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listCourseEnrollments(boolean administrator, long facultyId) {
        try {
            long courseId = readLong("Course ID");
            if (!administrator && !ACADEMICS.facultyOwnsCourse(facultyId, courseId)) {
                denyAccess();
                return;
            }
            List<Enrollment> enrollments = ACADEMICS.findEnrollmentsByCourse(courseId);
            if (enrollments.isEmpty()) System.out.println("No enrollments found.");
            else enrollments.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void changeEnrollmentStatus() {
        try {
            long enrollmentId = readLong("Enrollment ID");
            EnrollmentStatus status = EnrollmentStatus.valueOf(
                    readLine("New status (ACTIVE, DROPPED, COMPLETED)").toUpperCase());
            ACADEMICS.updateEnrollmentStatus(enrollmentId, status);
            System.out.println("Enrollment status updated.");
        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("Unable to update enrollment: " + e.getMessage());
        }
    }

    private static void markAttendance(boolean administrator, long facultyId) {
        try {
            long enrollmentId = readLong("Enrollment ID");
            if (!administrator && !ACADEMICS.facultyOwnsEnrollment(facultyId, enrollmentId)) {
                denyAccess();
                return;
            }
            LocalDate date = readDate("Attendance date (YYYY-MM-DD)");
            AttendanceStatus status = AttendanceStatus.valueOf(
                    readLine("Attendance (PRESENT or ABSENT)").toUpperCase());
            AttendanceEntry entry = ACADEMICS.markAttendance(enrollmentId, date, status);
            System.out.println("Attendance saved: " + entry);
        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("Unable to mark attendance: " + e.getMessage());
        }
    }

    private static void listAttendance(boolean administrator, long facultyId) {
        try {
            long enrollmentId = readLong("Enrollment ID");
            if (!administrator && !ACADEMICS.facultyOwnsEnrollment(facultyId, enrollmentId)) {
                denyAccess();
                return;
            }
            List<AttendanceEntry> attendance = ACADEMICS.findAttendanceByEnrollment(enrollmentId);
            if (attendance.isEmpty()) System.out.println("No attendance records found.");
            else attendance.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void createExamination(boolean administrator, long facultyId) {
        try {
            long courseId = readLong("Course ID");
            if (!administrator && !ACADEMICS.facultyOwnsCourse(facultyId, courseId)) {
                denyAccess();
                return;
            }
            Examination examination = ACADEMICS.createExamination(
                    courseId, readLine("Examination name"),
                    readAmount("Maximum marks"),
                    readDate("Examination date (YYYY-MM-DD)"));
            System.out.println("Examination created: " + examination);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listExaminations(boolean administrator, long facultyId) {
        try {
            long courseId = readLong("Course ID");
            if (!administrator && !ACADEMICS.facultyOwnsCourse(facultyId, courseId)) {
                denyAccess();
                return;
            }
            List<Examination> examinations = ACADEMICS.findExaminationsByCourse(courseId);
            if (examinations.isEmpty()) System.out.println("No examinations found.");
            else examinations.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void recordExamResult(boolean administrator, long facultyId) {
        try {
            long examinationId = readLong("Examination ID");
            if (!administrator && !ACADEMICS.facultyOwnsExamination(facultyId, examinationId)) {
                denyAccess();
                return;
            }
            String grade = readLine("Grade (optional)");
            ExamResult result = ACADEMICS.recordResult(
                    examinationId, readLong("Student ID"),
                    readAmountAllowZero("Marks obtained"),
                    grade.isBlank() ? null : grade);
            System.out.println("Exam result saved: " + result);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void listExamResults(boolean administrator, long facultyId) {
        try {
            long examinationId = readLong("Examination ID");
            if (!administrator && !ACADEMICS.facultyOwnsExamination(facultyId, examinationId)) {
                denyAccess();
                return;
            }
            List<ExamResult> results = ACADEMICS.findResultsByExamination(examinationId);
            if (results.isEmpty()) System.out.println("No examination results found.");
            else results.forEach(System.out::println);
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void publishExamination(boolean administrator, long facultyId) {
        try {
            long examinationId = readLong("Examination ID");
            if (!administrator && !ACADEMICS.facultyOwnsExamination(facultyId, examinationId)) {
                denyAccess();
                return;
            }
            ACADEMICS.publishExamination(examinationId);
            System.out.println("Examination published.");
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static void testConnection() {
        try (Connection connection = DBConnection.getConnection()) {
            System.out.println("Database Connected Successfully!");
            System.out.println("Database: " + connection.getCatalog());
        } catch (SQLException e) {
            printDatabaseError(e);
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt + ": ");
        return INPUT.nextLine().trim();
    }

    private static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] password = console.readPassword("%s: ", prompt);
            return password == null ? "" : new String(password);
        }
        return readLine(prompt);
    }

    private static long readLong(String prompt) {
        while (true) {
            try {
                return Long.parseLong(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid whole number.");
            }
        }
    }

    private static int readInt(String prompt, int minimum, int maximum) {
        while (true) {
            try {
                int value = Integer.parseInt(readLine(prompt));
                if (value >= minimum && value <= maximum) return value;
                System.out.println("Enter a value from " + minimum + " to " + maximum + ".");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid whole number.");
            }
        }
    }

    private static BigDecimal readAmount(String prompt) {
        while (true) {
            try {
                BigDecimal amount = new BigDecimal(readLine(prompt));
                if (amount.signum() > 0) return amount;
                System.out.println("Amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid amount.");
            }
        }
    }

    private static BigDecimal readAmountAllowZero(String prompt) {
        while (true) {
            try {
                BigDecimal amount = new BigDecimal(readLine(prompt));
                if (amount.signum() >= 0) return amount;
                System.out.println("Amount cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid amount.");
            }
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(readLine(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("Enter a valid date in YYYY-MM-DD format.");
            }
        }
    }

    private static void printDatabaseError(SQLException e) {
        System.err.println("Database operation failed: " + e.getMessage());
    }

    private static void denyAccess() {
        System.out.println("This option is available to administrators only.");
    }
}
