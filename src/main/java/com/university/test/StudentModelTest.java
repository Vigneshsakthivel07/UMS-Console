package com.university.test;

import com.university.model.Student;

public class StudentModelTest {

    public static void main(String[] args) {

        Student student = new Student(
                1L,
                "24IT001",
                "Arun Kumar",
                "arun@example.com",
                "9876543210",
                1L,
                2024
        );

        student.setStudentId(1L);

        System.out.println("Student Model Test");
        System.out.println("---------------------------");
        System.out.println(student);
        System.out.println("---------------------------");
        System.out.println("Student model test successful!");
    }
}