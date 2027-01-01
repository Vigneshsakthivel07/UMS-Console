package com.university.main;

import com.university.dao.StudentDAO;
import com.university.dao.impl.StudentDAOImpl;
import com.university.model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class StudentDAOTest {

    public static void main(String[] args) {

        StudentDAO studentDAO = new StudentDAOImpl();

        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        Student student = new Student();

        student.setRegisterNumber("IT" + suffix);
        student.setFullName("Student User");
        student.setPasswordHash("test-password");
        student.setEmail(suffix + "@example.com");
        student.setPhone("9876543210");
        student.setDepartment("IT");
        student.setUsername("student_" + suffix);
        student.setSemester(5);
        student.setActive(true);

        try {

            System.out.println("================================");
            System.out.println(" STUDENT DAO TESTING");
            System.out.println("================================");

            // 1. CREATE

            System.out.println("\n1. CREATE STUDENT");

            if (studentDAO.save(student)) {
                System.out.println("Student inserted successfully!");
            } else {
                System.out.println("Student insertion failed.");
                return;
            }

            // 2. FIND BY USERNAME

            System.out.println("\n2. FIND BY USERNAME");

            Optional<Student> result =
                    studentDAO.findByUsername(
                            student.getUsername());

            if (result.isEmpty()) {
                System.out.println("Student not found.");
                return;
            }

            Student savedStudent = result.get();

            System.out.println(savedStudent);

            long studentId = savedStudent.getStudentId();

            // 3. FIND BY ID

            System.out.println("\n3. FIND BY ID");

            studentDAO.findById(studentId)
                    .ifPresentOrElse(
                            System.out::println,
                            () -> System.out.println(
                                    "Student not found.")
                    );

            // 4. FIND ALL

            System.out.println("\n4. ALL STUDENTS");

            List<Student> students =
                    studentDAO.findAll();

            students.forEach(System.out::println);

            // 5. UPDATE

            System.out.println("\n5. UPDATE STUDENT");

            savedStudent.setFullName("Updated Student");
            savedStudent.setSemester(6);

            if (studentDAO.update(savedStudent)) {
                System.out.println("Student updated successfully!");
            } else {
                System.out.println("Student update failed.");
            }

            // 6. FIND BY DEPARTMENT

            System.out.println("\n6. DEPARTMENT: IT");

            studentDAO.findByDepartment("IT")
                    .forEach(System.out::println);

            // 7. FIND BY SEMESTER

            System.out.println("\n7. SEMESTER: 6");

            studentDAO.findBySemester(6)
                    .forEach(System.out::println);

            // 8. EXISTS

            System.out.println("\n8. CHECK STUDENT");

            System.out.println(
                    "Student exists: " +
                            studentDAO.existsById(studentId)
            );

            // 9. DELETE TEST RECORD

            System.out.println("\n9. DELETE STUDENT");

            if (studentDAO.deleteById(studentId)) {
                System.out.println("Student deleted successfully!");
            } else {
                System.out.println("Student deletion failed.");
            }

            System.out.println(
                    "Exists after deletion: " +
                            studentDAO.existsById(studentId)
            );

            System.out.println("\nDAO testing completed.");

        } catch (SQLException e) {

            System.err.println("Database operation failed!");
            System.err.println("Error: " + e.getMessage());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Code: " + e.getErrorCode());
        }
    }
}