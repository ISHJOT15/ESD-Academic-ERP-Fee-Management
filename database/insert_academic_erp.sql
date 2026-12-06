-- ============================================================================
-- Academic ERP - Module 6.2: CRUD Fee Details
-- Script 3: Seed Data (Departments, Employees, Domains, Students, Bills)
-- ============================================================================

USE academic_erp;

-- 1. Departments
INSERT INTO Departments (department_id, name, capacity) VALUES
    (1, 'Accounts', 25),
    (2, 'Admin', 30),
    (3, 'Outreach', 15),
    (4, 'Estate', 20);

-- 2. Employees (Accounts employee = ADMIN role for Module 6.2)
INSERT INTO Employees (employee_id, first_name, last_name, email, title, photograph_path, department) VALUES
    (1, 'Ishjot', 'Singh Makker', 'm.ishjot@gmail.com', 'Senior Accounts Officer', '/images/employees/emp1.png', 1),
    (2, 'Priya', 'Nair', 'priya.accounts@iiitb.ac.in', 'Accounts Executive', '/images/employees/emp2.png', 1),
    (3, 'Rohan', 'Verma', 'rohan.admin@iiitb.ac.in', 'Admin Coordinator', '/images/employees/emp3.png', 2);

-- 3. Domains
INSERT INTO Domains (domain_id, program, batch, capacity, qualification) VALUES
    (1, 'MTech CSE', '2026', 120, 'B.Tech / B.E. in CS/IT or Equivalent'),
    (2, 'iMTech CSE', '2026', 90, '10+2 with Mathematics & JEE Main'),
    (3, 'MTech ECE', '2026', 60, 'B.Tech / B.E. in ECE/EEE or Equivalent'),
    (4, 'MS Research', '2026', 30, 'B.Tech / M.Sc. with GATE/Research Aptitude');

-- 4. Students (Includes a Normal User Google account for RBAC verification)
INSERT INTO Students (student_id, roll_number, first_name, last_name, email, photograph_path, cgpa, total_credits, graduation_year, domain) VALUES
    (1, 'MT2026038', 'Ishjot', 'Makker', 'singhmakker.ishjot@gmail.com', '/images/students/mt2026038.png', 9.10, 16, 2028, 1),
    (2, 'MT2026011', 'Anurag', 'Sharma', 'anurag.sharma@iiitb.ac.in', '/images/students/mt2026011.png', 8.75, 16, 2028, 1),
    (3, 'MT2026070', 'Prakhar', 'Kulshrestha', 'prakhar.k@iiitb.ac.in', '/images/students/mt2026070.png', 8.40, 16, 2028, 1),
    (4, 'IMT2026001', 'Aarav', 'Mehta', 'aarav.mehta@iiitb.ac.in', '/images/students/imt2026001.png', 8.92, 20, 2031, 2),
    (5, 'IMT2026002', 'Diya', 'Kulkarni', 'diya.kulkarni@iiitb.ac.in', '/images/students/imt2026002.png', 9.25, 20, 2031, 2),
    (6, 'MT2026501', 'Aahan', 'Bajpayee', 'aahan.bajpayee@iiitb.ac.in', '/images/students/mt2026501.png', 8.60, 16, 2028, 3),
    (7, 'MS2026001', 'Kavya', 'Iyer', 'kavya.iyer@iiitb.ac.in', '/images/students/ms2026001.png', 9.05, 12, 2028, 4);

-- 5. Bills
INSERT INTO Bills (id, description, amount, bill_date, deadline) VALUES
    (1, 'Term 1 Tuition Fee - MTech CSE', 185000.00, '2026-08-01', '2026-08-31'),
    (2, 'Hostel & Mess Caution Deposit', 25000.00, '2026-08-05', '2026-09-05'),
    (3, 'Term 1 Tuition Fee - iMTech CSE', 165000.00, '2026-08-01', '2026-08-31'),
    (4, 'Late Library Fine - MT2026070', 1200.00, '2026-10-15', '2026-11-15'),
    (5, 'ECE Hardware Lab Kit Fee', 8500.00, '2026-08-10', '2026-09-10');

-- 6. Student_Bills
INSERT INTO Student_Bills (id, student_id, bill_id) VALUES
    -- MTech CSE domain fee assigned to MT2026038, MT2026011, MT2026070
    (1, 1, 1),
    (2, 2, 1),
    (3, 3, 1),
    -- Hostel & Mess deposit for MT2026038 and MT2026011
    (4, 1, 2),
    (5, 2, 2),
    -- iMTech CSE domain fee assigned to IMT2026001, IMT2026002
    (6, 4, 3),
    (7, 5, 3),
    -- Individual student fine for MT2026070
    (8, 3, 4),
    -- Individual / domain lab fee for MT2026501
    (9, 6, 5);

-- 7. Student_Payment (Partial/Full payment samples to test payment protection on update/delete)
INSERT INTO Student_Payment (id, student_id, description, amount, payment_date, bill_id) VALUES
    (1, 1, 'Term 1 Tuition Fee - Installment 1', 100000.00, '2026-08-15', 1),
    (2, 2, 'Hostel & Mess Caution Deposit - Full Payment', 25000.00, '2026-08-20', 2);
