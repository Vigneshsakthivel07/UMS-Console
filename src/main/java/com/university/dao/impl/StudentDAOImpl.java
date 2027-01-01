package com.university.dao.impl;

import com.university.dao.StudentDAO;
import com.university.model.Student;
import com.university.util.DBConnection;
import com.university.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentDAOImpl implements StudentDAO {

    private static final String SELECT_STUDENT = """
            SELECT s.*, d.department_name,
                   u.username, u.password_hash, u.is_active AS user_active,
                   u.created_at AS user_created_at
            FROM students s
            JOIN users u ON u.user_id = s.user_id
            JOIN departments d ON d.department_id = s.department_id
            """;

    @Override
    public boolean save(Student student) throws SQLException {
        validateStudent(student);
        student.setPasswordHash(PasswordUtil.hash(student.getPasswordHash()));

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long departmentId = resolveDepartment(con, student);
                student.setDepartmentId(departmentId);

                long userId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO users (username, password_hash, role, is_active) VALUES (?, ?, 'STUDENT', ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, student.getUsername());
                    ps.setString(2, student.getPasswordHash());
                    ps.setBoolean(3, student.isActive());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Unable to create student user");
                        userId = keys.getLong(1);
                    }
                }
                student.setUserId(userId);

                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO students (user_id, register_number, full_name, email, phone, department_id, academic_year, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    setStudentValues(ps, student);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Unable to create student");
                        student.setStudentId(keys.getLong(1));
                    }
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public Optional<Student> findById(Long id) throws SQLException {
        return queryOne(SELECT_STUDENT + " WHERE s.student_id = ?", id);
    }

    @Override
    public List<Student> findAll() throws SQLException {
        return queryList(SELECT_STUDENT + " ORDER BY s.student_id");
    }

    @Override
    public boolean update(Student student) throws SQLException {
        validateStudent(student);
        if (student.getStudentId() <= 0) return false;

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long departmentId = resolveDepartment(con, student);
                student.setDepartmentId(departmentId);

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE users SET username = ?, is_active = ? WHERE user_id = ?")) {
                    ps.setString(1, student.getUsername());
                    ps.setBoolean(2, student.isActive());
                    ps.setLong(3, student.getUserId());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE students SET register_number = ?, full_name = ?, email = ?, phone = ?, department_id = ?, academic_year = ?, is_active = ? WHERE student_id = ?")) {
                    setStudentUpdateValues(ps, student);
                    if (ps.executeUpdate() == 0) {
                        con.rollback();
                        return false;
                    }
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public boolean deleteById(Long id) throws SQLException {
        if (id == null) return false;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement find = con.prepareStatement(
                    "SELECT user_id FROM students WHERE student_id = ?")) {
                find.setLong(1, id);
                Long userId = null;
                try (ResultSet rs = find.executeQuery()) {
                    if (rs.next()) userId = rs.getLong("user_id");
                }
                if (userId == null) {
                    con.rollback();
                    return false;
                }
                try (PreparedStatement deleteStudent = con.prepareStatement(
                        "DELETE FROM students WHERE student_id = ?");
                     PreparedStatement deleteUser = con.prepareStatement(
                             "DELETE FROM users WHERE user_id = ?")) {
                    deleteStudent.setLong(1, id);
                    deleteStudent.executeUpdate();
                    deleteUser.setLong(1, userId);
                    deleteUser.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public Optional<Student> findByUsername(String username) throws SQLException {
        return queryOne(SELECT_STUDENT + " WHERE u.username = ?", username);
    }

    @Override
    public Optional<Student> findByUserId(long userId) throws SQLException {
        return queryOne(SELECT_STUDENT + " WHERE u.user_id = ?", userId);
    }

    @Override
    public List<Student> findByDepartment(String department) throws SQLException {
        return queryList(
                SELECT_STUDENT + " WHERE d.department_name = ? OR d.department_code = ? ORDER BY s.student_id",
                department,
                department == null ? null : department.toUpperCase());
    }

    @Override
    public List<Student> findBySemester(int semester) throws SQLException {
        List<Student> students = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     SELECT_STUDENT + " WHERE s.academic_year = ? ORDER BY s.student_id")) {
            ps.setInt(1, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) students.add(map(rs));
            }
        }
        return students;
    }

    @Override
    public boolean existsById(Long id) throws SQLException {
        if (id == null) return false;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM students WHERE student_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Optional<Student> queryOne(String sql, Object value) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (value instanceof Long longValue) ps.setLong(1, longValue);
            else ps.setObject(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private List<Student> queryList(String sql, Object... values) throws SQLException {
        List<Student> students = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) students.add(map(rs));
            }
        }
        return students;
    }

    private Student map(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setStudentId(rs.getLong("student_id"));
        student.setUserId(rs.getLong("user_id"));
        student.setRegisterNumber(rs.getString("register_number"));
        student.setFullName(rs.getString("full_name"));
        student.setEmail(rs.getString("email"));
        student.setPhone(rs.getString("phone"));
        student.setDepartmentId(rs.getLong("department_id"));
        student.setDepartment(rs.getString("department_name"));
        student.setAcademicYear(rs.getInt("academic_year"));
        student.setActive(rs.getBoolean("is_active"));
        student.setUsername(rs.getString("username"));
        student.setPasswordHash(rs.getString("password_hash"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) student.setCreatedAt(created.toLocalDateTime());
        return student;
    }

    private long resolveDepartment(Connection con, Student student) throws SQLException {
        String name = student.getDepartment();
        if (name == null || name.isBlank()) {
            if (student.getDepartmentId() > 0) return student.getDepartmentId();
            throw new SQLException("Student department is required");
        }

        try (PreparedStatement ps = con.prepareStatement(
                "SELECT department_id FROM departments WHERE department_name = ? OR department_code = ?")) {
            ps.setString(1, name);
            ps.setString(2, name.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong("department_id");
            }
        }
        String code = name.toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (code.isEmpty()) code = "DEPT";
        code = code.substring(0, Math.min(20, code.length()));
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO departments (department_name, department_code) VALUES (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, code);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Unable to create department");
                return keys.getLong(1);
            }
        }
    }

    private void setStudentValues(PreparedStatement ps, Student student) throws SQLException {
        ps.setLong(1, student.getUserId());
        ps.setString(2, student.getRegisterNumber());
        ps.setString(3, student.getFullName());
        ps.setString(4, student.getEmail());
        ps.setString(5, student.getPhone());
        ps.setLong(6, student.getDepartmentId());
        ps.setInt(7, student.getAcademicYear());
        ps.setBoolean(8, student.isActive());
    }

    private void setStudentUpdateValues(PreparedStatement ps, Student student) throws SQLException {
        ps.setString(1, student.getRegisterNumber());
        ps.setString(2, student.getFullName());
        ps.setString(3, student.getEmail());
        ps.setString(4, student.getPhone());
        ps.setLong(5, student.getDepartmentId());
        ps.setInt(6, student.getAcademicYear());
        ps.setBoolean(7, student.isActive());
        ps.setLong(8, student.getStudentId());
    }

    private void validateStudent(Student student) throws SQLException {
        if (student == null) throw new SQLException("Student is required");
        if (student.getUsername() == null || student.getUsername().isBlank())
            throw new SQLException("Student username is required");
        if (student.getPasswordHash() == null || student.getPasswordHash().isBlank())
            throw new SQLException("Student password is required");
        if (student.getRegisterNumber() == null || student.getRegisterNumber().isBlank())
            throw new SQLException("Register number is required");
        if (student.getFullName() == null || student.getFullName().isBlank())
            throw new SQLException("Student name is required");
        if (student.getEmail() == null || student.getEmail().isBlank())
            throw new SQLException("Student email is required");
        if (student.getAcademicYear() < 1 || student.getAcademicYear() > 6)
            throw new SQLException("Academic year must be between 1 and 6");
    }

}
