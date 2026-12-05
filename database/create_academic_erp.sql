-- ============================================================================
-- Academic ERP - Module 6.2: CRUD Fee Details
-- Script 1: Table Creation (DDL without Foreign Keys)
-- Database: academic_erp
-- Reference: Academic-ERP Database Design
-- ============================================================================

CREATE DATABASE IF NOT EXISTS academic_erp
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE academic_erp;

-- 1. Domains (Academic programs & batches)
CREATE TABLE IF NOT EXISTS Domains (
    domain_id BIGINT NOT NULL AUTO_INCREMENT,
    program VARCHAR(100) NOT NULL,
    batch VARCHAR(50) NOT NULL,
    capacity INT NOT NULL,
    qualification VARCHAR(150) NOT NULL,
    PRIMARY KEY (domain_id)
) ENGINE=InnoDB;

-- 2. Students
CREATE TABLE IF NOT EXISTS Students (
    student_id BIGINT NOT NULL AUTO_INCREMENT,
    roll_number VARCHAR(30) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NULL,
    email VARCHAR(150) NOT NULL,
    photograph_path VARCHAR(255) NULL,
    cgpa DECIMAL(4, 2) NULL,
    total_credits INT NOT NULL DEFAULT 0,
    graduation_year INT NULL,
    domain BIGINT NOT NULL,
    PRIMARY KEY (student_id),
    UNIQUE KEY uk_students_roll_number (roll_number),
    UNIQUE KEY uk_students_email (email)
) ENGINE=InnoDB;

-- 3. Departments
CREATE TABLE IF NOT EXISTS Departments (
    department_id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    PRIMARY KEY (department_id),
    UNIQUE KEY uk_departments_name (name)
) ENGINE=InnoDB;

-- 4. Employees
CREATE TABLE IF NOT EXISTS Employees (
    employee_id BIGINT NOT NULL AUTO_INCREMENT,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NULL,
    email VARCHAR(150) NOT NULL,
    title VARCHAR(100) NULL,
    photograph_path VARCHAR(255) NULL,
    department BIGINT NOT NULL,
    PRIMARY KEY (employee_id),
    UNIQUE KEY uk_employees_email (email)
) ENGINE=InnoDB;

-- 5. Bills (Fee items / templates)
CREATE TABLE IF NOT EXISTS Bills (
    id BIGINT NOT NULL AUTO_INCREMENT,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    bill_date DATE NOT NULL,
    deadline DATE NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- 6. Student_Bills (Mapping between Students and Bills)
CREATE TABLE IF NOT EXISTS Student_Bills (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    bill_id BIGINT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- 7. Student_Payment (Payment records referencing Student and Bill)
CREATE TABLE IF NOT EXISTS Student_Payment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    description VARCHAR(255) NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_date DATE NOT NULL,
    bill_id BIGINT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;
