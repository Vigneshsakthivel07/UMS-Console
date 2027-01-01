package com.university.dao.impl;

import com.university.dao.AcademicDAO;
import com.university.enums.AttendanceStatus;
import com.university.enums.CourseStatus;
import com.university.enums.EnrollmentStatus;
import com.university.model.AttendanceEntry;
import com.university.model.Course;
import com.university.model.Department;
import com.university.model.Enrollment;
import com.university.model.ExamResult;
import com.university.model.Examination;
import com.university.model.FacultyProfile;
import com.university.util.DBConnection;
import com.university.util.GradeScale;
import com.university.util.PasswordUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AcademicDAOImpl implements AcademicDAO {

    @Override
    public Department createDepartment(String name, String code) throws SQLException {
        requireText(name, "Department name");
        requireText(code, "Department code");
        String sql = "INSERT INTO departments (department_name, department_code) VALUES (?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name.trim());
            statement.setString(2, code.trim().toUpperCase());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Department was inserted without a generated ID");
                return new Department(keys.getLong(1), name.trim(), code.trim().toUpperCase());
            }
        }
    }

    @Override
    public List<Department> findAllDepartments() throws SQLException {
        List<Department> departments = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT department_id, department_name, department_code FROM departments ORDER BY department_name");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                departments.add(new Department(
                        results.getLong("department_id"),
                        results.getString("department_name"),
                        results.getString("department_code")));
            }
        }
        return departments;
    }

    @Override
    public Department updateDepartment(long departmentId, String name, String code)
            throws SQLException {
        if (departmentId <= 0) throw new SQLException("A valid department ID is required");
        requireText(name, "Department name");
        requireText(code, "Department code");
        String normalizedCode = code.trim().toUpperCase();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE departments
                     SET department_name = ?, department_code = ?
                     WHERE department_id = ?
                     """)) {
            statement.setString(1, name.trim());
            statement.setString(2, normalizedCode);
            statement.setLong(3, departmentId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Department not found: " + departmentId);
            }
        }
        return new Department(departmentId, name.trim(), normalizedCode);
    }

    @Override
    public FacultyProfile createFaculty(String username, String password,
                                        String employeeCode, String fullName,
                                        String email, long departmentId) throws SQLException {
        requireText(username, "Username");
        requireText(password, "Password");
        requireText(employeeCode, "Employee code");
        requireText(fullName, "Faculty name");
        requireText(email, "Faculty email");
        if (departmentId <= 0) throw new SQLException("A valid department ID is required");

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long userId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO users (username, password_hash, role, is_active)
                        VALUES (?, ?, 'FACULTY', TRUE)
                        """, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, username.trim());
                    statement.setString(2, PasswordUtil.hash(password));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Faculty user was inserted without a generated ID");
                        userId = keys.getLong(1);
                    }
                }

                long facultyId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO faculty
                            (user_id, employee_code, full_name, email, department_id, is_active)
                        VALUES (?, ?, ?, ?, ?, TRUE)
                        """, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, userId);
                    statement.setString(2, employeeCode.trim());
                    statement.setString(3, fullName.trim());
                    statement.setString(4, email.trim());
                    statement.setLong(5, departmentId);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Faculty profile was inserted without a generated ID");
                        facultyId = keys.getLong(1);
                    }
                }
                String departmentName = findDepartmentName(connection, departmentId);
                connection.commit();
                return new FacultyProfile(facultyId, userId, username.trim(),
                        employeeCode.trim(), fullName.trim(), email.trim(),
                        departmentId, departmentName, true);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<FacultyProfile> findAllFaculty() throws SQLException {
        List<FacultyProfile> faculty = new ArrayList<>();
        String sql = """
                SELECT f.faculty_id, f.user_id, u.username, f.employee_code,
                       f.full_name, f.email, f.department_id, d.department_name,
                       f.is_active
                FROM faculty f
                JOIN users u ON u.user_id = f.user_id
                JOIN departments d ON d.department_id = f.department_id
                ORDER BY f.faculty_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                faculty.add(new FacultyProfile(
                        results.getLong("faculty_id"), results.getLong("user_id"),
                        results.getString("username"), results.getString("employee_code"),
                        results.getString("full_name"), results.getString("email"),
                        results.getLong("department_id"), results.getString("department_name"),
                        results.getBoolean("is_active")));
            }
        }
        return faculty;
    }

    @Override
    public FacultyProfile updateFaculty(long facultyId, String employeeCode,
                                        String fullName, String email,
                                        long departmentId) throws SQLException {
        if (facultyId <= 0) throw new SQLException("A valid faculty ID is required");
        requireText(employeeCode, "Employee code");
        requireText(fullName, "Faculty name");
        requireText(email, "Faculty email");
        if (departmentId <= 0) throw new SQLException("A valid department ID is required");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE faculty
                     SET employee_code = ?, full_name = ?, email = ?, department_id = ?
                     WHERE faculty_id = ?
                     """)) {
            statement.setString(1, employeeCode.trim());
            statement.setString(2, fullName.trim());
            statement.setString(3, email.trim());
            statement.setLong(4, departmentId);
            statement.setLong(5, facultyId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Faculty profile not found: " + facultyId);
            }
        }
        return findAllFaculty().stream()
                .filter(faculty -> faculty.facultyId() == facultyId)
                .findFirst()
                .orElseThrow(() -> new SQLException("Faculty profile update could not be reloaded"));
    }

    @Override
    public FacultyProfile findFacultyByUserId(long userId) throws SQLException {
        String sql = """
                SELECT f.faculty_id, f.user_id, u.username, f.employee_code,
                       f.full_name, f.email, f.department_id, d.department_name,
                       f.is_active
                FROM faculty f
                JOIN users u ON u.user_id = f.user_id
                JOIN departments d ON d.department_id = f.department_id
                WHERE f.user_id = ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Faculty profile not found");
                return new FacultyProfile(
                        result.getLong("faculty_id"), result.getLong("user_id"),
                        result.getString("username"), result.getString("employee_code"),
                        result.getString("full_name"), result.getString("email"),
                        result.getLong("department_id"), result.getString("department_name"),
                        result.getBoolean("is_active"));
            }
        }
    }

    @Override
    public boolean facultyOwnsCourse(long facultyId, long courseId) throws SQLException {
        return exists("SELECT 1 FROM courses WHERE faculty_id = ? AND course_id = ?",
                facultyId, courseId);
    }

    @Override
    public boolean facultyOwnsEnrollment(long facultyId, long enrollmentId)
            throws SQLException {
        return exists("""
                SELECT 1 FROM course_enrollments e
                JOIN courses c ON c.course_id = e.course_id
                WHERE c.faculty_id = ? AND e.enrollment_id = ?
                """, facultyId, enrollmentId);
    }

    @Override
    public boolean facultyOwnsExamination(long facultyId, long examinationId)
            throws SQLException {
        return exists("""
                SELECT 1 FROM examinations e
                JOIN courses c ON c.course_id = e.course_id
                WHERE c.faculty_id = ? AND e.examination_id = ?
                """, facultyId, examinationId);
    }

    @Override
    public Course createCourse(String code, String name, int credits,
                               int maxCapacity, Long facultyId,
                               long departmentId) throws SQLException {
        requireText(code, "Course code");
        requireText(name, "Course name");
        if (credits <= 0) throw new SQLException("Course credits must be greater than zero");
        if (maxCapacity <= 0) throw new SQLException("Course capacity must be greater than zero");
        if (departmentId <= 0) throw new SQLException("A valid department ID is required");
        String sql = """
                INSERT INTO courses
                    (course_code, course_name, credits, max_capacity, faculty_id, department_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, code.trim());
            statement.setString(2, name.trim());
            statement.setInt(3, credits);
            statement.setInt(4, maxCapacity);
            if (facultyId == null || facultyId <= 0) statement.setNull(5, java.sql.Types.BIGINT);
            else statement.setLong(5, facultyId);
            statement.setLong(6, departmentId);
            statement.executeUpdate();
            long courseId;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Course was inserted without a generated ID");
                courseId = keys.getLong(1);
            }
            return new Course(courseId, code.trim(), name.trim(), credits,
                    maxCapacity, facultyId, departmentId,
                    findDepartmentName(connection, departmentId), CourseStatus.ACTIVE);
        }
    }

    @Override
    public List<Course> findAllCourses() throws SQLException {
        List<Course> courses = new ArrayList<>();
        String sql = """
                SELECT c.course_id, c.course_code, c.course_name, c.credits,
                       c.max_capacity, c.faculty_id, c.department_id,
                       d.department_name, c.course_status
                FROM courses c
                JOIN departments d ON d.department_id = c.department_id
                ORDER BY c.course_code
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                long facultyValue = results.getLong("faculty_id");
                Long facultyId = results.wasNull() ? null : facultyValue;
                courses.add(new Course(
                        results.getLong("course_id"), results.getString("course_code"),
                        results.getString("course_name"), results.getInt("credits"),
                        results.getInt("max_capacity"), facultyId,
                        results.getLong("department_id"), results.getString("department_name"),
                        CourseStatus.valueOf(results.getString("course_status"))));
            }
        }
        return courses;
    }

    @Override
    public void assignCourseFaculty(long courseId, Long facultyId) throws SQLException {
        if (courseId <= 0) throw new SQLException("A valid course ID is required");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE courses SET faculty_id = ? WHERE course_id = ?")) {
            if (facultyId == null || facultyId <= 0) {
                statement.setNull(1, java.sql.Types.BIGINT);
            } else {
                statement.setLong(1, facultyId);
            }
            statement.setLong(2, courseId);
            if (statement.executeUpdate() != 1) throw new SQLException("Course not found: " + courseId);
        }
    }

    @Override
    public void setCourseStatus(long courseId, boolean active) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE courses SET course_status = ? WHERE course_id = ?")) {
            statement.setString(1, active ? CourseStatus.ACTIVE.name() : CourseStatus.INACTIVE.name());
            statement.setLong(2, courseId);
            if (statement.executeUpdate() != 1) throw new SQLException("Course not found: " + courseId);
        }
    }

    @Override
    public Enrollment enrollStudent(long studentId, long courseId,
                                    java.time.LocalDate enrollmentDate) throws SQLException {
        if (studentId <= 0 || courseId <= 0) throw new SQLException("Valid student and course IDs are required");
        if (enrollmentDate == null) throw new SQLException("Enrollment date is required");

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int capacity;
                String courseStatus;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT max_capacity, course_status FROM courses WHERE course_id = ? FOR UPDATE")) {
                    statement.setLong(1, courseId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Course not found: " + courseId);
                        capacity = result.getInt("max_capacity");
                        courseStatus = result.getString("course_status");
                    }
                }
                if (!CourseStatus.ACTIVE.name().equals(courseStatus)) {
                    throw new SQLException("Cannot enroll into an inactive course");
                }

                Long existingId = null;
                String existingStatus = null;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT enrollment_id, enrollment_status
                        FROM course_enrollments
                        WHERE student_id = ? AND course_id = ?
                        FOR UPDATE
                        """)) {
                    statement.setLong(1, studentId);
                    statement.setLong(2, courseId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) {
                            existingId = result.getLong("enrollment_id");
                            existingStatus = result.getString("enrollment_status");
                        }
                    }
                }
                if (EnrollmentStatus.ACTIVE.name().equals(existingStatus)) {
                    throw new SQLException("Student is already enrolled in this course");
                }
                if (existingId != null && !EnrollmentStatus.DROPPED.name().equals(existingStatus)) {
                    throw new SQLException("A completed enrollment cannot be reactivated");
                }

                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT COUNT(*) FROM course_enrollments
                        WHERE course_id = ? AND enrollment_status = 'ACTIVE'
                        """)) {
                    statement.setLong(1, courseId);
                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        if (result.getInt(1) >= capacity) throw new SQLException("Course has reached capacity");
                    }
                }

                long enrollmentId;
                if (existingId != null) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE course_enrollments
                            SET enrollment_status = 'ACTIVE', enrollment_date = ?
                            WHERE enrollment_id = ?
                            """)) {
                        statement.setDate(1, java.sql.Date.valueOf(enrollmentDate));
                        statement.setLong(2, existingId);
                        statement.executeUpdate();
                    }
                    enrollmentId = existingId;
                } else {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            INSERT INTO course_enrollments
                                (student_id, course_id, enrollment_date, enrollment_status)
                            VALUES (?, ?, ?, 'ACTIVE')
                            """, Statement.RETURN_GENERATED_KEYS)) {
                        statement.setLong(1, studentId);
                        statement.setLong(2, courseId);
                        statement.setDate(3, java.sql.Date.valueOf(enrollmentDate));
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Enrollment was inserted without a generated ID");
                            enrollmentId = keys.getLong(1);
                        }
                    }
                }
                connection.commit();
                return findEnrollmentById(enrollmentId);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public void updateEnrollmentStatus(long enrollmentId, EnrollmentStatus status)
            throws SQLException {
        if (status == null) throw new SQLException("Enrollment status is required");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE course_enrollments SET enrollment_status = ? WHERE enrollment_id = ?")) {
            statement.setString(1, status.name());
            statement.setLong(2, enrollmentId);
            if (statement.executeUpdate() != 1) throw new SQLException("Enrollment not found: " + enrollmentId);
        }
    }

    @Override
    public List<Enrollment> findEnrollmentsByStudent(long studentId) throws SQLException {
        List<Enrollment> enrollments = new ArrayList<>();
        String sql = """
                SELECT e.enrollment_id, e.student_id, s.full_name, e.course_id,
                       c.course_code, c.course_name, e.enrollment_date, e.enrollment_status
                FROM course_enrollments e
                JOIN students s ON s.student_id = e.student_id
                JOIN courses c ON c.course_id = e.course_id
                WHERE e.student_id = ?
                ORDER BY e.enrollment_date DESC, e.enrollment_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) enrollments.add(mapEnrollment(results));
            }
        }
        return enrollments;
    }

    @Override
    public List<Enrollment> findEnrollmentsByCourse(long courseId) throws SQLException {
        List<Enrollment> enrollments = new ArrayList<>();
        String sql = """
                SELECT e.enrollment_id, e.student_id, s.full_name, e.course_id,
                       c.course_code, c.course_name, e.enrollment_date, e.enrollment_status
                FROM course_enrollments e
                JOIN students s ON s.student_id = e.student_id
                JOIN courses c ON c.course_id = e.course_id
                WHERE e.course_id = ?
                ORDER BY e.enrollment_date DESC, e.enrollment_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, courseId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) enrollments.add(mapEnrollment(results));
            }
        }
        return enrollments;
    }

    @Override
    public AttendanceEntry markAttendance(long enrollmentId, java.time.LocalDate date,
                                          AttendanceStatus status) throws SQLException {
        if (enrollmentId <= 0) throw new SQLException("A valid enrollment ID is required");
        if (date == null || status == null) throw new SQLException("Attendance date and status are required");
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT enrollment_status FROM course_enrollments WHERE enrollment_id = ? FOR UPDATE")) {
                    statement.setLong(1, enrollmentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Enrollment not found: " + enrollmentId);
                        if (!EnrollmentStatus.ACTIVE.name().equals(result.getString("enrollment_status"))) {
                            throw new SQLException("Attendance can only be recorded for active enrollments");
                        }
                    }
                }

                Long attendanceId = null;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT attendance_id FROM attendance
                        WHERE enrollment_id = ? AND attendance_date = ?
                        FOR UPDATE
                        """)) {
                    statement.setLong(1, enrollmentId);
                    statement.setDate(2, java.sql.Date.valueOf(date));
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) attendanceId = result.getLong("attendance_id");
                    }
                }

                if (attendanceId == null) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            INSERT INTO attendance (enrollment_id, attendance_date, attendance_status)
                            VALUES (?, ?, ?)
                            """, Statement.RETURN_GENERATED_KEYS)) {
                        statement.setLong(1, enrollmentId);
                        statement.setDate(2, java.sql.Date.valueOf(date));
                        statement.setString(3, status.name());
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Attendance was inserted without a generated ID");
                            attendanceId = keys.getLong(1);
                        }
                    }
                } else {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE attendance SET attendance_status = ? WHERE attendance_id = ?")) {
                        statement.setString(1, status.name());
                        statement.setLong(2, attendanceId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
                return new AttendanceEntry(attendanceId, enrollmentId, date, status);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<AttendanceEntry> findAttendanceByEnrollment(long enrollmentId)
            throws SQLException {
        List<AttendanceEntry> attendance = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT attendance_id, enrollment_id, attendance_date, attendance_status
                     FROM attendance
                     WHERE enrollment_id = ?
                     ORDER BY attendance_date, attendance_id
                     """)) {
            statement.setLong(1, enrollmentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    attendance.add(new AttendanceEntry(
                            results.getLong("attendance_id"), results.getLong("enrollment_id"),
                            results.getDate("attendance_date").toLocalDate(),
                            AttendanceStatus.valueOf(results.getString("attendance_status"))));
                }
            }
        }
        return attendance;
    }

    @Override
    public List<AttendanceEntry> findAttendanceByStudent(long studentId)
            throws SQLException {
        List<AttendanceEntry> attendance = new ArrayList<>();
        String sql = """
                SELECT a.attendance_id, a.enrollment_id, a.attendance_date,
                       a.attendance_status
                FROM attendance a
                JOIN course_enrollments e ON e.enrollment_id = a.enrollment_id
                WHERE e.student_id = ?
                ORDER BY a.attendance_date DESC, a.attendance_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    attendance.add(new AttendanceEntry(
                            results.getLong("attendance_id"), results.getLong("enrollment_id"),
                            results.getDate("attendance_date").toLocalDate(),
                            AttendanceStatus.valueOf(results.getString("attendance_status"))));
                }
            }
        }
        return attendance;
    }

    @Override
    public Examination createExamination(long courseId, String name,
                                         BigDecimal maximumMarks,
                                         java.time.LocalDate date) throws SQLException {
        if (courseId <= 0) throw new SQLException("A valid course ID is required");
        requireText(name, "Examination name");
        if (maximumMarks == null || maximumMarks.signum() <= 0) {
            throw new SQLException("Maximum marks must be greater than zero");
        }
        if (maximumMarks.stripTrailingZeros().scale() > 2) {
            throw new SQLException("Maximum marks supports at most two decimal places");
        }
        if (date == null) throw new SQLException("Examination date is required");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO examinations (course_id, examination_name, maximum_marks, examination_date)
                     VALUES (?, ?, ?, ?)
                     """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, courseId);
            statement.setString(2, name.trim());
            statement.setBigDecimal(3, maximumMarks);
            statement.setDate(4, java.sql.Date.valueOf(date));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Examination was inserted without a generated ID");
                return findExaminationById(keys.getLong(1));
            }
        }
    }

    @Override
    public List<Examination> findExaminationsByCourse(long courseId) throws SQLException {
        List<Examination> exams = new ArrayList<>();
        String sql = """
                SELECT e.examination_id, e.course_id, c.course_code,
                       e.examination_name, e.maximum_marks, e.examination_date,
                       e.is_published
                FROM examinations e
                JOIN courses c ON c.course_id = e.course_id
                WHERE e.course_id = ?
                ORDER BY e.examination_date, e.examination_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, courseId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) exams.add(mapExamination(results));
            }
        }
        return exams;
    }

    @Override
    public void publishExamination(long examinationId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE examinations SET is_published = TRUE WHERE examination_id = ?")) {
            statement.setLong(1, examinationId);
            if (statement.executeUpdate() != 1) throw new SQLException("Examination not found: " + examinationId);
        }
    }

    @Override
    public ExamResult recordResult(long examinationId, long studentId,
                                   BigDecimal marks, String grade) throws SQLException {
        if (examinationId <= 0 || studentId <= 0) throw new SQLException("Valid examination and student IDs are required");
        if (marks == null || marks.signum() < 0) throw new SQLException("Marks cannot be negative");
        if (marks.stripTrailingZeros().scale() > 2) throw new SQLException("Marks support at most two decimal places");
        if (grade != null && grade.length() > 5) throw new SQLException("Grade cannot exceed five characters");

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long courseId;
                BigDecimal maximumMarks;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT course_id, maximum_marks, is_published
                        FROM examinations WHERE examination_id = ? FOR UPDATE
                        """)) {
                    statement.setLong(1, examinationId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Examination not found: " + examinationId);
                        if (result.getBoolean("is_published")) {
                            throw new SQLException("Published examination results cannot be changed");
                        }
                        courseId = result.getLong("course_id");
                        maximumMarks = result.getBigDecimal("maximum_marks");
                    }
                }
                if (marks.compareTo(maximumMarks) > 0) {
                    throw new SQLException("Marks cannot exceed the examination maximum");
                }
                if (grade == null || grade.isBlank()) {
                    try {
                        grade = GradeScale.gradeFor(marks, maximumMarks);
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        throw new SQLException("Unable to calculate grade: " + e.getMessage(), e);
                    }
                } else if (grade.length() > 5) {
                    throw new SQLException("Grade cannot exceed five characters");
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT 1 FROM course_enrollments
                        WHERE course_id = ? AND student_id = ?
                          AND enrollment_status IN ('ACTIVE', 'COMPLETED')
                        """)) {
                    statement.setLong(1, courseId);
                    statement.setLong(2, studentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Student is not enrolled in this course");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO exam_results
                            (examination_id, student_id, marks_obtained, grade)
                        VALUES (?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                            marks_obtained = VALUES(marks_obtained), grade = VALUES(grade)
                        """)) {
                    statement.setLong(1, examinationId);
                    statement.setLong(2, studentId);
                    statement.setBigDecimal(3, marks);
                    statement.setString(4, grade);
                    statement.executeUpdate();
                }
                connection.commit();
                for (ExamResult result : findResultsByExamination(examinationId)) {
                    if (result.studentId() == studentId) return result;
                }
                throw new SQLException("Result was saved but could not be reloaded");
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<ExamResult> findResultsByExamination(long examinationId)
            throws SQLException {
        List<ExamResult> results = new ArrayList<>();
        String sql = """
                SELECT r.result_id, r.examination_id, r.student_id,
                       s.full_name, r.marks_obtained, r.grade
                FROM exam_results r
                JOIN students s ON s.student_id = r.student_id
                WHERE r.examination_id = ?
                ORDER BY s.full_name, r.result_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, examinationId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(new ExamResult(
                            rows.getLong("result_id"), rows.getLong("examination_id"),
                            rows.getLong("student_id"), rows.getString("full_name"),
                            rows.getBigDecimal("marks_obtained"), rows.getString("grade")));
                }
            }
        }
        return results;
    }

    @Override
    public List<ExamResult> findResultsByStudent(long studentId) throws SQLException {
        List<ExamResult> results = new ArrayList<>();
        String sql = """
                SELECT r.result_id, r.examination_id, r.student_id,
                       s.full_name, r.marks_obtained, r.grade
                FROM exam_results r
                JOIN students s ON s.student_id = r.student_id
                WHERE r.student_id = ?
                ORDER BY r.examination_id, r.result_id
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(new ExamResult(
                            rows.getLong("result_id"), rows.getLong("examination_id"),
                            rows.getLong("student_id"), rows.getString("full_name"),
                            rows.getBigDecimal("marks_obtained"), rows.getString("grade")));
                }
            }
        }
        return results;
    }

    private Enrollment findEnrollmentById(long enrollmentId) throws SQLException {
        String sql = """
                SELECT e.enrollment_id, e.student_id, s.full_name, e.course_id,
                       c.course_code, c.course_name, e.enrollment_date, e.enrollment_status
                FROM course_enrollments e
                JOIN students s ON s.student_id = e.student_id
                JOIN courses c ON c.course_id = e.course_id
                WHERE e.enrollment_id = ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, enrollmentId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Enrollment saved but could not be reloaded");
                return mapEnrollment(result);
            }
        }
    }

    private Enrollment mapEnrollment(ResultSet result) throws SQLException {
        return new Enrollment(
                result.getLong("enrollment_id"), result.getLong("student_id"),
                result.getString("full_name"), result.getLong("course_id"),
                result.getString("course_code"), result.getString("course_name"),
                result.getDate("enrollment_date").toLocalDate(),
                EnrollmentStatus.valueOf(result.getString("enrollment_status")));
    }

    private Examination findExaminationById(long examinationId) throws SQLException {
        String sql = """
                SELECT e.examination_id, e.course_id, c.course_code,
                       e.examination_name, e.maximum_marks, e.examination_date,
                       e.is_published
                FROM examinations e
                JOIN courses c ON c.course_id = e.course_id
                WHERE e.examination_id = ?
                """;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, examinationId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Examination saved but could not be reloaded");
                return mapExamination(result);
            }
        }
    }

    private Examination mapExamination(ResultSet result) throws SQLException {
        return new Examination(
                result.getLong("examination_id"), result.getLong("course_id"),
                result.getString("course_code"), result.getString("examination_name"),
                result.getBigDecimal("maximum_marks"),
                result.getDate("examination_date").toLocalDate(),
                result.getBoolean("is_published"));
    }

    private String findDepartmentName(Connection connection, long departmentId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT department_name FROM departments WHERE department_id = ?")) {
            statement.setLong(1, departmentId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Department not found: " + departmentId);
                return result.getString("department_name");
            }
        }
    }

    private void requireText(String value, String label) throws SQLException {
        if (value == null || value.isBlank()) throw new SQLException(label + " is required");
    }

    private boolean exists(String sql, long firstId, long secondId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, firstId);
            statement.setLong(2, secondId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}
