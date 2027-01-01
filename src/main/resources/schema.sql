
CREATE DATABASE IF NOT EXISTS university_management
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE university_management;

-- 1. USERS
CREATE TABLE users (
                       user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                       username VARCHAR(50) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       role VARCHAR(20) NOT NULL,
                       is_active BOOLEAN DEFAULT TRUE,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       CONSTRAINT chk_user_role
                           CHECK (role IN ('ADMIN', 'FACULTY', 'STUDENT', 'ACCOUNTANT'))
);

-- 2. DEPARTMENTS
CREATE TABLE departments (
                             department_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                             department_name VARCHAR(100) NOT NULL UNIQUE,
                             department_code VARCHAR(20) NOT NULL UNIQUE
);

-- 3. STUDENTS
CREATE TABLE students (
                          student_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          user_id BIGINT NOT NULL UNIQUE,
                          register_number VARCHAR(30) NOT NULL UNIQUE,
                          full_name VARCHAR(100) NOT NULL,
                          email VARCHAR(120) NOT NULL UNIQUE,
                          phone VARCHAR(15) NOT NULL,
                          department_id BIGINT NOT NULL,
                          academic_year INT NOT NULL,
                          is_active BOOLEAN DEFAULT TRUE,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT fk_student_user
                              FOREIGN KEY (user_id) REFERENCES users(user_id),

                          CONSTRAINT fk_student_department
                              FOREIGN KEY (department_id) REFERENCES departments(department_id),

                          CONSTRAINT chk_academic_year
                              CHECK (academic_year BETWEEN 1 AND 6)
);

-- 4. FACULTY
CREATE TABLE faculty (
                         faculty_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         user_id BIGINT NOT NULL UNIQUE,
                         employee_code VARCHAR(30) NOT NULL UNIQUE,
                         full_name VARCHAR(100) NOT NULL,
                         email VARCHAR(120) NOT NULL UNIQUE,
                         department_id BIGINT NOT NULL,
                         is_active BOOLEAN DEFAULT TRUE,

                         CONSTRAINT fk_faculty_user
                             FOREIGN KEY (user_id) REFERENCES users(user_id),

                         CONSTRAINT fk_faculty_department
                             FOREIGN KEY (department_id) REFERENCES departments(department_id)
);

-- 5. COURSES
CREATE TABLE courses (
                         course_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         course_code VARCHAR(30) NOT NULL UNIQUE,
                         course_name VARCHAR(120) NOT NULL,
                         credits INT NOT NULL,
                         max_capacity INT NOT NULL,
                         faculty_id BIGINT,
                         department_id BIGINT NOT NULL,
                         course_status VARCHAR(20) DEFAULT 'ACTIVE',

                         CONSTRAINT fk_course_faculty
                             FOREIGN KEY (faculty_id) REFERENCES faculty(faculty_id),

                         CONSTRAINT fk_course_department
                             FOREIGN KEY (department_id) REFERENCES departments(department_id),

                         CONSTRAINT chk_course_credits CHECK (credits > 0),
                         CONSTRAINT chk_course_capacity CHECK (max_capacity > 0),
                         CONSTRAINT chk_course_status
                             CHECK (course_status IN ('ACTIVE', 'INACTIVE'))
);

-- 6. COURSE ENROLLMENTS
CREATE TABLE course_enrollments (
                                    enrollment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                    student_id BIGINT NOT NULL,
                                    course_id BIGINT NOT NULL,
                                    enrollment_date DATE NOT NULL,
                                    enrollment_status VARCHAR(20) DEFAULT 'ACTIVE',

                                    CONSTRAINT fk_enrollment_student
                                        FOREIGN KEY (student_id) REFERENCES students(student_id),

                                    CONSTRAINT fk_enrollment_course
                                        FOREIGN KEY (course_id) REFERENCES courses(course_id),

                                    CONSTRAINT uq_student_course
                                        UNIQUE (student_id, course_id),

                                    CONSTRAINT chk_enrollment_status
                                        CHECK (enrollment_status IN ('ACTIVE', 'DROPPED', 'COMPLETED'))
);

-- 7. ATTENDANCE
CREATE TABLE attendance (
                            attendance_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                            enrollment_id BIGINT NOT NULL,
                            attendance_date DATE NOT NULL,
                            attendance_status VARCHAR(10) NOT NULL,

                            CONSTRAINT fk_attendance_enrollment
                                FOREIGN KEY (enrollment_id)
                                    REFERENCES course_enrollments(enrollment_id),

                            CONSTRAINT uq_enrollment_attendance
                                UNIQUE (enrollment_id, attendance_date),

                            CONSTRAINT chk_attendance_status
                                CHECK (attendance_status IN ('PRESENT', 'ABSENT'))
);

-- 8. EXAMINATIONS
CREATE TABLE examinations (
                              examination_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                              course_id BIGINT NOT NULL,
                              examination_name VARCHAR(100) NOT NULL,
                              maximum_marks DECIMAL(6,2) NOT NULL,
                              examination_date DATE NOT NULL,
                              is_published BOOLEAN DEFAULT FALSE,

                              CONSTRAINT fk_exam_course
                                  FOREIGN KEY (course_id) REFERENCES courses(course_id),

                              CONSTRAINT chk_maximum_marks
                                  CHECK (maximum_marks > 0)
);

-- 9. EXAM RESULTS
CREATE TABLE exam_results (
                              result_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                              examination_id BIGINT NOT NULL,
                              student_id BIGINT NOT NULL,
                              marks_obtained DECIMAL(6,2) NOT NULL,
                              grade VARCHAR(5),

                              CONSTRAINT fk_result_exam
                                  FOREIGN KEY (examination_id)
                                      REFERENCES examinations(examination_id),

                              CONSTRAINT fk_result_student
                                  FOREIGN KEY (student_id)
                                      REFERENCES students(student_id),

                              CONSTRAINT uq_exam_student
                                  UNIQUE (examination_id, student_id),

                              CONSTRAINT chk_marks
                                  CHECK (marks_obtained >= 0)
);

-- 10. FEE INVOICES
CREATE TABLE fee_invoices (
                              invoice_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                              invoice_number VARCHAR(40) NOT NULL UNIQUE,
                              student_id BIGINT NOT NULL,
                              total_amount DECIMAL(12,2) NOT NULL,
                              paid_amount DECIMAL(12,2) DEFAULT 0,
                              due_date DATE NOT NULL,
                              invoice_status VARCHAR(20) DEFAULT 'PENDING',

                              CONSTRAINT fk_invoice_student
                                  FOREIGN KEY (student_id) REFERENCES students(student_id),

                              CONSTRAINT chk_invoice_amount
                                  CHECK (total_amount > 0),

                              CONSTRAINT chk_paid_amount
                                  CHECK (paid_amount >= 0 AND paid_amount <= total_amount),

                              CONSTRAINT chk_invoice_status
                                  CHECK (invoice_status IN ('PENDING', 'PARTIAL', 'PAID'))
);

-- 11. PAYMENTS
CREATE TABLE payments (
                          payment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          invoice_id BIGINT NOT NULL,
                          transaction_reference VARCHAR(100) NOT NULL UNIQUE,
                          amount DECIMAL(12,2) NOT NULL,
                          payment_method VARCHAR(30) NOT NULL,
                          payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          payment_status VARCHAR(20) DEFAULT 'SUCCESS',

                          CONSTRAINT fk_payment_invoice
                              FOREIGN KEY (invoice_id) REFERENCES fee_invoices(invoice_id),

                          CONSTRAINT chk_payment_amount
                              CHECK (amount > 0),

                          CONSTRAINT chk_payment_status
                              CHECK (payment_status IN ('SUCCESS', 'FAILED', 'REFUNDED'))
);

-- 12. PAYMENT REFUND LEDGER
CREATE TABLE payment_refunds (
                                refund_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                payment_id BIGINT NOT NULL,
                                refund_reference VARCHAR(100) NOT NULL UNIQUE,
                                refund_amount DECIMAL(12,2) NOT NULL,
                                reason VARCHAR(255) NOT NULL,
                                refunded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT fk_refund_payment
                                    FOREIGN KEY (payment_id) REFERENCES payments(payment_id),

                                CONSTRAINT chk_refund_amount CHECK (refund_amount > 0)
);
