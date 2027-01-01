package com.university.dao;

import com.university.enums.AttendanceStatus;
import com.university.enums.EnrollmentStatus;
import com.university.model.AttendanceEntry;
import com.university.model.Course;
import com.university.model.Department;
import com.university.model.Enrollment;
import com.university.model.ExamResult;
import com.university.model.Examination;
import com.university.model.FacultyProfile;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface AcademicDAO {

    Department createDepartment(String name, String code) throws SQLException;

    List<Department> findAllDepartments() throws SQLException;

    Department updateDepartment(long departmentId, String name, String code)
            throws SQLException;

    FacultyProfile createFaculty(String username, String password,
                                 String employeeCode, String fullName,
                                 String email, long departmentId) throws SQLException;

    List<FacultyProfile> findAllFaculty() throws SQLException;

    FacultyProfile updateFaculty(long facultyId, String employeeCode,
                                 String fullName, String email,
                                 long departmentId) throws SQLException;

    FacultyProfile findFacultyByUserId(long userId) throws SQLException;

    boolean facultyOwnsCourse(long facultyId, long courseId) throws SQLException;

    boolean facultyOwnsEnrollment(long facultyId, long enrollmentId)
            throws SQLException;

    boolean facultyOwnsExamination(long facultyId, long examinationId)
            throws SQLException;

    Course createCourse(String code, String name, int credits,
                        int maxCapacity, Long facultyId,
                        long departmentId) throws SQLException;

    List<Course> findAllCourses() throws SQLException;

    void assignCourseFaculty(long courseId, Long facultyId) throws SQLException;

    void setCourseStatus(long courseId, boolean active) throws SQLException;

    Enrollment enrollStudent(long studentId, long courseId,
                             LocalDate enrollmentDate) throws SQLException;

    void updateEnrollmentStatus(long enrollmentId, EnrollmentStatus status)
            throws SQLException;

    List<Enrollment> findEnrollmentsByStudent(long studentId) throws SQLException;

    List<Enrollment> findEnrollmentsByCourse(long courseId) throws SQLException;

    AttendanceEntry markAttendance(long enrollmentId, LocalDate date,
                                   AttendanceStatus status) throws SQLException;

    List<AttendanceEntry> findAttendanceByEnrollment(long enrollmentId)
            throws SQLException;

    List<AttendanceEntry> findAttendanceByStudent(long studentId)
            throws SQLException;

    Examination createExamination(long courseId, String name,
                                  BigDecimal maximumMarks, LocalDate date)
            throws SQLException;

    List<Examination> findExaminationsByCourse(long courseId) throws SQLException;

    void publishExamination(long examinationId) throws SQLException;

    ExamResult recordResult(long examinationId, long studentId,
                            BigDecimal marks, String grade) throws SQLException;

    List<ExamResult> findResultsByExamination(long examinationId)
            throws SQLException;

    List<ExamResult> findResultsByStudent(long studentId) throws SQLException;
}
