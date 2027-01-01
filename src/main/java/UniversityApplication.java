import com.university.dao.StudentDAO;
import com.university.dao.impl.StudentDAOImpl;
import com.university.model.Student;
import com.university.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class UniversityApplication {

    private static final StudentDAO STUDENTS = new StudentDAOImpl();
    private static final Scanner INPUT = new Scanner(System.in);

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("connection-test")) {
            testConnection();
            return;
        }

        while (true) {
            printMenu();
            switch (readLine("Choose an option")) {
                case "1" -> createStudent();
                case "2" -> listStudents();
                case "3" -> findStudent();
                case "4" -> updateStudent();
                case "5" -> deleteStudent();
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
        System.out.println("0. Exit");
    }

    private static void createStudent() {
        try {
            Student student = new Student();
            student.setUsername(readLine("Username"));
            student.setPasswordHash(readLine("Password hash (leave blank for default)"));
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

    private static void printDatabaseError(SQLException e) {
        System.err.println("Database operation failed: " + e.getMessage());
    }
}
