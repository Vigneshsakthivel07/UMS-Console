package com.university.dao;

import com.university.dao.impl.AcademicDAOImpl;
import com.university.dao.impl.StudentDAOImpl;
import com.university.dao.impl.UserDAOImpl;
import com.university.enums.AttendanceStatus;
import com.university.enums.UserRole;
import com.university.model.AttendanceEntry;
import com.university.model.Course;
import com.university.model.Department;
import com.university.model.Enrollment;
import com.university.model.ExamResult;
import com.university.model.Examination;
import com.university.model.FacultyProfile;
import com.university.model.Student;
import com.university.util.DBConnection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcademicDAOIntegrationTest {

    @Test
    @EnabledIfSystemProperty(named = "academic.integration", matches = "true")
    void persistsAcademicWorkflowAndRespectsPublishedResults() throws SQLException {
        AcademicDAO academics = new AcademicDAOImpl();
        StudentDAO students = new StudentDAOImpl();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        long departmentId = 0;
        long facultyId = 0;
        long facultyUserId = 0;
        long studentId = 0;
        long studentUserId = 0;
        long courseId = 0;
        long enrollmentId = 0;
        long examinationId = 0;

        try {
            Department department = academics.createDepartment("Integration " + suffix, "T" + suffix);
            departmentId = department.departmentId();

            FacultyProfile faculty = academics.createFaculty(
                    "faculty_" + suffix, "faculty-test-password",
                    "EMP-" + suffix, "Integration Faculty",
                    "faculty_" + suffix + "@example.test", departmentId);
            facultyId = faculty.facultyId();
            facultyUserId = faculty.userId();
            assertEquals(department.name(), faculty.departmentName());
            Department renamed = academics.updateDepartment(
                    departmentId, "Integration Updated " + suffix, "U" + suffix);
            assertEquals(renamed.name(), academics.findFacultyByUserId(facultyUserId).departmentName());
            UserDAO users = new UserDAOImpl();
            assertEquals(UserRole.FACULTY,
                    users.authenticate(faculty.username(), "faculty-test-password")
                            .orElseThrow().role());

            Student student = new Student();
            student.setUsername("student_" + suffix);
            student.setPasswordHash("student-test-password");
            student.setRegisterNumber("REG-" + suffix);
            student.setFullName("Integration Student");
            student.setEmail("student_" + suffix + "@example.test");
            student.setPhone("1234567890");
            student.setDepartmentId(departmentId);
            student.setAcademicYear(1);
            students.save(student);
            studentId = student.getStudentId();
            studentUserId = student.getUserId();
            assertEquals(UserRole.STUDENT,
                    users.authenticate(student.getUsername(), "student-test-password")
                            .orElseThrow().role());
            assertTrue(users.authenticate(student.getUsername(), "wrong-password").isEmpty());
            users.setAccountActive(studentUserId, false);
            assertTrue(users.authenticate(student.getUsername(), "student-test-password").isEmpty());
            users.setAccountActive(studentUserId, true);

            Course course = academics.createCourse(
                    "CRS-" + suffix, "Integration Course", 3, 10,
                    facultyId, departmentId);
            courseId = course.courseId();
            assertEquals(renamed.name(), course.departmentName());
            assertTrue(academics.facultyOwnsCourse(facultyId, courseId));
            academics.assignCourseFaculty(courseId, null);
            assertTrue(!academics.facultyOwnsCourse(facultyId, courseId));
            academics.assignCourseFaculty(courseId, facultyId);

            Enrollment enrollment = academics.enrollStudent(studentId, courseId, LocalDate.now());
            enrollmentId = enrollment.enrollmentId();
            assertEquals(1, academics.findEnrollmentsByStudent(studentId).size());
            assertTrue(academics.facultyOwnsEnrollment(facultyId, enrollmentId));

            AttendanceEntry firstAttendance = academics.markAttendance(
                    enrollmentId, LocalDate.now(), AttendanceStatus.PRESENT);
            AttendanceEntry correctedAttendance = academics.markAttendance(
                    enrollmentId, LocalDate.now(), AttendanceStatus.ABSENT);
            assertEquals(firstAttendance.attendanceId(), correctedAttendance.attendanceId());
            assertEquals(AttendanceStatus.ABSENT, correctedAttendance.status());
            assertEquals(1, academics.findAttendanceByStudent(studentId).size());

            Examination examination = academics.createExamination(
                    courseId, "Integration Exam", new BigDecimal("100.00"), LocalDate.now());
            examinationId = examination.examinationId();
            assertTrue(academics.facultyOwnsExamination(facultyId, examinationId));

            ExamResult result = academics.recordResult(
                    examinationId, studentId, new BigDecimal("87.50"), "A");
            assertEquals(new BigDecimal("87.50"), result.marksObtained());
            assertEquals(1, academics.findResultsByExamination(examinationId).size());
            assertEquals(1, academics.findResultsByStudent(studentId).size());

            academics.publishExamination(examinationId);
            long publishedExaminationId = examinationId;
            long publishedStudentId = studentId;
            assertThrows(SQLException.class, () -> academics.recordResult(
                    publishedExaminationId, publishedStudentId, new BigDecimal("90.00"), "A"));
            assertTrue(academics.findExaminationsByCourse(courseId).get(0).published());
        } finally {
            cleanup(examinationId, enrollmentId, courseId, facultyId,
                    facultyUserId, studentId, studentUserId, departmentId);
        }
    }

    private void cleanup(long examinationId, long enrollmentId, long courseId,
                         long facultyId, long facultyUserId, long studentId,
                         long studentUserId, long departmentId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (examinationId > 0) {
                delete(connection, "DELETE FROM exam_results WHERE examination_id = ?", examinationId);
                delete(connection, "DELETE FROM examinations WHERE examination_id = ?", examinationId);
            }
            if (enrollmentId > 0) {
                delete(connection, "DELETE FROM attendance WHERE enrollment_id = ?", enrollmentId);
                delete(connection, "DELETE FROM course_enrollments WHERE enrollment_id = ?", enrollmentId);
            }
            if (courseId > 0) delete(connection, "DELETE FROM courses WHERE course_id = ?", courseId);
            if (facultyId > 0) delete(connection, "DELETE FROM faculty WHERE faculty_id = ?", facultyId);
            if (facultyUserId > 0) delete(connection, "DELETE FROM users WHERE user_id = ?", facultyUserId);
            if (studentId > 0) delete(connection, "DELETE FROM students WHERE student_id = ?", studentId);
            if (studentUserId > 0) delete(connection, "DELETE FROM users WHERE user_id = ?", studentUserId);
            if (departmentId > 0) delete(connection, "DELETE FROM departments WHERE department_id = ?", departmentId);
        }
    }

    private void delete(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }
}
