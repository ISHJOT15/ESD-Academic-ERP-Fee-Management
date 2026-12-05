-- ============================================================================
-- Academic ERP - Module 6.2: CRUD Fee Details
-- Script 2: Foreign Keys, Unique Constraints, Check Constraints & Indexes
-- ============================================================================

USE academic_erp;

-- Foreign Keys for Students -> Domains
ALTER TABLE Students
    ADD CONSTRAINT fk_students_domain
        FOREIGN KEY (domain) REFERENCES Domains (domain_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- Foreign Keys for Employees -> Departments
ALTER TABLE Employees
    ADD CONSTRAINT fk_employees_department
        FOREIGN KEY (department) REFERENCES Departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- Foreign Keys and Unique Constraint for Student_Bills -> Students, Bills
ALTER TABLE Student_Bills
    ADD CONSTRAINT fk_student_bills_student
        FOREIGN KEY (student_id) REFERENCES Students (student_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    ADD CONSTRAINT fk_student_bills_bill
        FOREIGN KEY (bill_id) REFERENCES Bills (id)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    ADD CONSTRAINT uk_student_bills_student_bill
        UNIQUE (student_id, bill_id);

-- Foreign Keys for Student_Payment -> Students, Bills
ALTER TABLE Student_Payment
    ADD CONSTRAINT fk_student_payment_student
        FOREIGN KEY (student_id) REFERENCES Students (student_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    ADD CONSTRAINT fk_student_payment_bill
        FOREIGN KEY (bill_id) REFERENCES Bills (id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- Domain Integrity Check Constraints
ALTER TABLE Domains
    ADD CONSTRAINT chk_domains_capacity CHECK (capacity > 0);

ALTER TABLE Departments
    ADD CONSTRAINT chk_departments_capacity CHECK (capacity > 0);

ALTER TABLE Bills
    ADD CONSTRAINT chk_bills_amount CHECK (amount > 0),
    ADD CONSTRAINT chk_bills_dates CHECK (deadline >= bill_date);

ALTER TABLE Student_Payment
    ADD CONSTRAINT chk_student_payment_amount CHECK (amount > 0);

-- Helpful Indexes for Search and Filtering
CREATE INDEX idx_students_domain ON Students (domain);
CREATE INDEX idx_employees_department ON Employees (department);
CREATE INDEX idx_student_bills_bill_id ON Student_Bills (bill_id);
CREATE INDEX idx_student_payment_student_bill ON Student_Payment (student_id, bill_id);
