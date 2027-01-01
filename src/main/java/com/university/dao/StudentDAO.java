package com.university.dao;

import com.university.model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface StudentDAO
        extends GenericDAO<Student, Long> {

    Optional<Student> findByUsername(String username)
            throws SQLException;

    Optional<Student> findByUserId(long userId)
            throws SQLException;

    List<Student> findByDepartment(String department)
            throws SQLException;

    List<Student> findBySemester(int semester)
            throws SQLException;

    boolean existsById(Long id)
            throws SQLException;
}