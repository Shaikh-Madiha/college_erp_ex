-- ==============================================================================
-- College ERP Database Schema - V8 Comprehensive Seed Data
-- Database: PostgreSQL 16
-- Scope: Faculty, Courses, Allocations, Students, Attendance, Fees, and Exams
-- ==============================================================================

DO $$
DECLARE
    v_college_id BIGINT;
    v_dept_id BIGINT;
    v_prog_id BIGINT;
    v_year_id BIGINT;
    v_sem3_id BIGINT;
    v_sec_a_id BIGINT;
    v_fac_turing_id BIGINT;
    v_fac_lovelace_id BIGINT;
    v_fac_hopper_id BIGINT;
    v_course_cs101_id BIGINT;
    v_course_cs102_id BIGINT;
    v_course_cs103_id BIGINT;
    v_course_cs104_id BIGINT;
    v_stud_aarav_id BIGINT;
    v_stud_priya_id BIGINT;
    v_stud_rohan_id BIGINT;
    v_stud_sneha_id BIGINT;
    v_stud_vikram_id BIGINT;
    v_att_session_id BIGINT;
    v_head_tui_id BIGINT;
    v_head_lab_id BIGINT;
    v_head_lib_id BIGINT;
    v_head_dev_id BIGINT;
    v_head_exam_id BIGINT;
    v_fee_struct_id BIGINT;
    v_due_aarav_id BIGINT;
    v_due_priya_id BIGINT;
    v_due_rohan_id BIGINT;
    v_due_sneha_id BIGINT;
    v_exam_term_mid_id BIGINT;
    v_exam_term_end_id BIGINT;
    v_ce_cs101_id BIGINT;
    v_ce_cs102_id BIGINT;
    v_ce_cs103_id BIGINT;
BEGIN
    -- 1. Identify Existing Core References
    SELECT id INTO v_college_id FROM colleges WHERE code = 'CX-ENG';
    SELECT id INTO v_dept_id FROM departments WHERE college_id = v_college_id AND code = 'CSE';
    SELECT id INTO v_prog_id FROM programs WHERE department_id = v_dept_id AND code = 'BTECH-CSE';
    SELECT id INTO v_year_id FROM academic_years WHERE year_name = '2026-2027';

    -- Ensure Semester 3 exists for BTECH-CSE
    INSERT INTO semesters (program_id, academic_year_id, semester_number, term_type, start_date, end_date)
    VALUES (v_prog_id, v_year_id, 3, 'ODD', '2026-08-01', '2026-12-15')
    ON CONFLICT (program_id, academic_year_id, semester_number) DO UPDATE SET term_type = EXCLUDED.term_type
    RETURNING id INTO v_sem3_id;

    IF v_sem3_id IS NULL THEN
        SELECT id INTO v_sem3_id FROM semesters WHERE program_id = v_prog_id AND academic_year_id = v_year_id AND semester_number = 3;
    END IF;

    -- Ensure Section A exists for Sem 3
    INSERT INTO sections (semester_id, name, capacity)
    VALUES (v_sem3_id, 'Section A', 60)
    ON CONFLICT (semester_id, name) DO NOTHING
    RETURNING id INTO v_sec_a_id;

    IF v_sec_a_id IS NULL THEN
        SELECT id INTO v_sec_a_id FROM sections WHERE semester_id = v_sem3_id AND name = 'Section A';
    END IF;

    -- 2. Seed Faculty Members
    INSERT INTO faculty (
        college_id, employee_id, first_name, last_name, email, phone_number,
        department_id, designation, qualification, specialization, joining_date, status
    ) VALUES (
        v_college_id, 'FAC-CX-001', 'Alan', 'Turing', 'alan.turing@college.erp', '+91-9876500101',
        v_dept_id, 'Professor & HOD', 'Ph.D. Computer Science', 'Theory of Computation, Algorithms', '2020-07-01', 'ACTIVE'
    ) ON CONFLICT (employee_id) DO UPDATE SET designation = EXCLUDED.designation
    RETURNING id INTO v_fac_turing_id;
    IF v_fac_turing_id IS NULL THEN SELECT id INTO v_fac_turing_id FROM faculty WHERE email = 'alan.turing@college.erp'; END IF;

    INSERT INTO faculty (
        college_id, employee_id, first_name, last_name, email, phone_number,
        department_id, designation, qualification, specialization, joining_date, status
    ) VALUES (
        v_college_id, 'FAC-CX-002', 'Ada', 'Lovelace', 'ada.lovelace@college.erp', '+91-9876500102',
        v_dept_id, 'Associate Professor', 'Ph.D. Software Engineering', 'Programming Systems, Compilers', '2021-08-15', 'ACTIVE'
    ) ON CONFLICT (employee_id) DO UPDATE SET designation = EXCLUDED.designation
    RETURNING id INTO v_fac_lovelace_id;
    IF v_fac_lovelace_id IS NULL THEN SELECT id INTO v_fac_lovelace_id FROM faculty WHERE email = 'ada.lovelace@college.erp'; END IF;

    INSERT INTO faculty (
        college_id, employee_id, first_name, last_name, email, phone_number,
        department_id, designation, qualification, specialization, joining_date, status
    ) VALUES (
        v_college_id, 'FAC-CX-003', 'Grace', 'Hopper', 'grace.hopper@college.erp', '+91-9876500103',
        v_dept_id, 'Assistant Professor', 'M.Tech Computer Science', 'Database Architecture, Systems', '2022-01-10', 'ACTIVE'
    ) ON CONFLICT (employee_id) DO UPDATE SET designation = EXCLUDED.designation
    RETURNING id INTO v_fac_hopper_id;
    IF v_fac_hopper_id IS NULL THEN SELECT id INTO v_fac_hopper_id FROM faculty WHERE email = 'grace.hopper@college.erp'; END IF;

    -- 3. Seed Courses
    INSERT INTO courses (department_id, program_id, code, name, credits, course_type, semester_number, syllabus)
    VALUES (v_dept_id, v_prog_id, 'CS101', 'Data Structures & Algorithms', 4, 'THEORY', 3, 'Linear & non-linear structures, Trees, Graphs, Dynamic Programming')
    ON CONFLICT (department_id, code) DO UPDATE SET credits = EXCLUDED.credits
    RETURNING id INTO v_course_cs101_id;
    IF v_course_cs101_id IS NULL THEN SELECT id INTO v_course_cs101_id FROM courses WHERE department_id = v_dept_id AND code = 'CS101'; END IF;

    INSERT INTO courses (department_id, program_id, code, name, credits, course_type, semester_number, syllabus)
    VALUES (v_dept_id, v_prog_id, 'CS102', 'Operating Systems & System Calls', 4, 'THEORY', 3, 'Process scheduling, Concurrency, Virtual memory, File systems')
    ON CONFLICT (department_id, code) DO UPDATE SET credits = EXCLUDED.credits
    RETURNING id INTO v_course_cs102_id;
    IF v_course_cs102_id IS NULL THEN SELECT id INTO v_course_cs102_id FROM courses WHERE department_id = v_dept_id AND code = 'CS102'; END IF;

    INSERT INTO courses (department_id, program_id, code, name, credits, course_type, semester_number, syllabus)
    VALUES (v_dept_id, v_prog_id, 'CS103', 'Database Management Systems', 4, 'THEORY', 3, 'Relational model, Normalization, ACID transactions, Indexing & B-Trees')
    ON CONFLICT (department_id, code) DO UPDATE SET credits = EXCLUDED.credits
    RETURNING id INTO v_course_cs103_id;
    IF v_course_cs103_id IS NULL THEN SELECT id INTO v_course_cs103_id FROM courses WHERE department_id = v_dept_id AND code = 'CS103'; END IF;

    INSERT INTO courses (department_id, program_id, code, name, credits, course_type, semester_number, syllabus)
    VALUES (v_dept_id, v_prog_id, 'CS104', 'Computer Networks & Protocols', 3, 'THEORY', 3, 'OSI stack, TCP/IP, Routing algorithms, DNS, HTTP/3 & TLS')
    ON CONFLICT (department_id, code) DO UPDATE SET credits = EXCLUDED.credits
    RETURNING id INTO v_course_cs104_id;
    IF v_course_cs104_id IS NULL THEN SELECT id INTO v_course_cs104_id FROM courses WHERE department_id = v_dept_id AND code = 'CS104'; END IF;

    -- 4. Faculty Course Allocations
    INSERT INTO faculty_course_allocations (faculty_id, course_id, section_id, academic_year_id)
    VALUES
        (v_fac_turing_id, v_course_cs101_id, v_sec_a_id, v_year_id),
        (v_fac_lovelace_id, v_course_cs102_id, v_sec_a_id, v_year_id),
        (v_fac_hopper_id, v_course_cs103_id, v_sec_a_id, v_year_id)
    ON CONFLICT DO NOTHING;

    -- 5. Seed Students
    INSERT INTO students (
        college_id, enrolment_no, roll_number, first_name, last_name, email, phone_number,
        dob, gender, blood_group, admission_date, program_id, current_semester, section_id,
        academic_year_id, status, guardian_name, guardian_phone, address
    ) VALUES (
        v_college_id, 'ENR-2026-C01-P01-0001', '26CS001', 'Aarav', 'Sharma', 'aarav.sharma@college.erp', '+91-9876543210',
        '2005-04-12', 'MALE', 'O+', '2026-08-01', v_prog_id, 3, v_sec_a_id,
        v_year_id, 'ACTIVE', 'Ramesh Sharma', '+91-9876500001', '124 Park Avenue, Tech Hub, Bengaluru'
    ) ON CONFLICT (enrolment_no) DO UPDATE SET current_semester = EXCLUDED.current_semester
    RETURNING id INTO v_stud_aarav_id;
    IF v_stud_aarav_id IS NULL THEN SELECT id INTO v_stud_aarav_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0001'; END IF;

    INSERT INTO students (
        college_id, enrolment_no, roll_number, first_name, last_name, email, phone_number,
        dob, gender, blood_group, admission_date, program_id, current_semester, section_id,
        academic_year_id, status, guardian_name, guardian_phone, address
    ) VALUES (
        v_college_id, 'ENR-2026-C01-P01-0002', '26CS002', 'Priya', 'Patel', 'priya.patel@college.erp', '+91-9812345678',
        '2005-09-24', 'FEMALE', 'B+', '2026-08-01', v_prog_id, 3, v_sec_a_id,
        v_year_id, 'ACTIVE', 'Sanjay Patel', '+91-9812300002', '45 Lake View Residency, Ahmedabad'
    ) ON CONFLICT (enrolment_no) DO UPDATE SET current_semester = EXCLUDED.current_semester
    RETURNING id INTO v_stud_priya_id;
    IF v_stud_priya_id IS NULL THEN SELECT id INTO v_stud_priya_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0002'; END IF;

    INSERT INTO students (
        college_id, enrolment_no, roll_number, first_name, last_name, email, phone_number,
        dob, gender, blood_group, admission_date, program_id, current_semester, section_id,
        academic_year_id, status, guardian_name, guardian_phone, address
    ) VALUES (
        v_college_id, 'ENR-2026-C01-P01-0003', '26CS003', 'Rohan', 'Verma', 'rohan.verma@college.erp', '+91-9765432109',
        '2004-11-15', 'MALE', 'A+', '2026-08-01', v_prog_id, 3, v_sec_a_id,
        v_year_id, 'ACTIVE', 'Deepak Verma', '+91-9765400003', '78 Sector 14, Noida'
    ) ON CONFLICT (enrolment_no) DO UPDATE SET current_semester = EXCLUDED.current_semester
    RETURNING id INTO v_stud_rohan_id;
    IF v_stud_rohan_id IS NULL THEN SELECT id INTO v_stud_rohan_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0003'; END IF;

    INSERT INTO students (
        college_id, enrolment_no, roll_number, first_name, last_name, email, phone_number,
        dob, gender, blood_group, admission_date, program_id, current_semester, section_id,
        academic_year_id, status, guardian_name, guardian_phone, address
    ) VALUES (
        v_college_id, 'ENR-2026-C01-P01-0004', '26CS004', 'Sneha', 'Kulkarni', 'sneha.k@college.erp', '+91-9654321098',
        '2005-02-18', 'FEMALE', 'AB+', '2026-08-01', v_prog_id, 3, v_sec_a_id,
        v_year_id, 'ACTIVE', 'Vilas Kulkarni', '+91-9654300004', '88 Shivaji Nagar, Pune'
    ) ON CONFLICT (enrolment_no) DO UPDATE SET current_semester = EXCLUDED.current_semester
    RETURNING id INTO v_stud_sneha_id;
    IF v_stud_sneha_id IS NULL THEN SELECT id INTO v_stud_sneha_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0004'; END IF;

    INSERT INTO students (
        college_id, enrolment_no, roll_number, first_name, last_name, email, phone_number,
        dob, gender, blood_group, admission_date, program_id, current_semester, section_id,
        academic_year_id, status, guardian_name, guardian_phone, address
    ) VALUES (
        v_college_id, 'ENR-2026-C01-P01-0005', '26CS005', 'Vikram', 'Malhotra', 'vikram.m@college.erp', '+91-9543210987',
        '2004-07-30', 'MALE', 'O-', '2026-08-01', v_prog_id, 3, v_sec_a_id,
        v_year_id, 'ACTIVE', 'Rajesh Malhotra', '+91-9543200005', '302 Model Town, Delhi'
    ) ON CONFLICT (enrolment_no) DO UPDATE SET current_semester = EXCLUDED.current_semester
    RETURNING id INTO v_stud_vikram_id;
    IF v_stud_vikram_id IS NULL THEN SELECT id INTO v_stud_vikram_id FROM students WHERE enrolment_no = 'ENR-2026-C01-P01-0005'; END IF;

    -- 6. Seed Attendance Session & Records
    INSERT INTO attendance_sessions (
        college_id, course_id, section_id, faculty_id, session_date, period_number, status, topic
    ) VALUES (
        v_college_id, v_course_cs101_id, v_sec_a_id, v_fac_turing_id, CURRENT_DATE, 1, 'COMPLETED', 'Red-Black Trees & Binary Heaps'
    ) ON CONFLICT (course_id, section_id, session_date, period_number) DO UPDATE SET status = 'COMPLETED'
    RETURNING id INTO v_att_session_id;

    IF v_att_session_id IS NULL THEN
        SELECT id INTO v_att_session_id FROM attendance_sessions
        WHERE course_id = v_course_cs101_id AND section_id = v_sec_a_id AND session_date = CURRENT_DATE AND period_number = 1;
    END IF;

    INSERT INTO attendance_records (session_id, student_id, status, remarks)
    VALUES
        (v_att_session_id, v_stud_aarav_id, 'PRESENT', 'On time'),
        (v_att_session_id, v_stud_priya_id, 'PRESENT', 'On time'),
        (v_att_session_id, v_stud_rohan_id, 'ABSENT', 'Medical leave submitted'),
        (v_att_session_id, v_stud_sneha_id, 'PRESENT', 'On time'),
        (v_att_session_id, v_stud_vikram_id, 'LATE', 'Late by 10 mins')
    ON CONFLICT (session_id, student_id) DO NOTHING;

    -- 7. Seed Fee Heads
    INSERT INTO fee_heads (college_id, code, name, description)
    VALUES
        (v_college_id, 'TUITION', 'Tuition & Lecture Instruction Fee', 'Core semester academic classroom instruction'),
        (v_college_id, 'LAB', 'Computer & Science Practical Lab Fee', 'Advanced computing cluster and lab usage'),
        (v_college_id, 'LIBRARY', 'Digital Library & Research Database Access', 'Access to IEEE, ACM, and campus central library'),
        (v_college_id, 'DEV', 'Campus Development & Infrastructure Fund', 'Smart classrooms and sports facilities'),
        (v_college_id, 'EXAM', 'Semester Examination & Grade Card Processing', 'Examination conduct and official grade sheets')
    ON CONFLICT (college_id, code) DO NOTHING;

    SELECT id INTO v_head_tui_id FROM fee_heads WHERE college_id = v_college_id AND code = 'TUITION';
    SELECT id INTO v_head_lab_id FROM fee_heads WHERE college_id = v_college_id AND code = 'LAB';
    SELECT id INTO v_head_lib_id FROM fee_heads WHERE college_id = v_college_id AND code = 'LIBRARY';
    SELECT id INTO v_head_dev_id FROM fee_heads WHERE college_id = v_college_id AND code = 'DEV';
    SELECT id INTO v_head_exam_id FROM fee_heads WHERE college_id = v_college_id AND code = 'EXAM';

    -- 8. Seed Fee Structure & Items (Total: ₹75,000)
    INSERT INTO fee_structures (
        college_id, program_id, academic_year_id, semester_number, name, total_amount, due_date
    ) VALUES (
        v_college_id, v_prog_id, v_year_id, 3, 'B.Tech CSE - Semester 3 Standard Fee (2026-2027)', 75000.00, '2026-10-31'
    ) ON CONFLICT (college_id, program_id, academic_year_id, semester_number) DO UPDATE SET total_amount = EXCLUDED.total_amount
    RETURNING id INTO v_fee_struct_id;

    IF v_fee_struct_id IS NULL THEN
        SELECT id INTO v_fee_struct_id FROM fee_structures
        WHERE college_id = v_college_id AND program_id = v_prog_id AND academic_year_id = v_year_id AND semester_number = 3;
    END IF;

    INSERT INTO fee_structure_items (fee_structure_id, fee_head_id, amount)
    VALUES
        (v_fee_struct_id, v_head_tui_id, 50000.00),
        (v_fee_struct_id, v_head_lab_id, 10000.00),
        (v_fee_struct_id, v_head_lib_id, 5000.00),
        (v_fee_struct_id, v_head_dev_id, 5000.00),
        (v_fee_struct_id, v_head_exam_id, 5000.00)
    ON CONFLICT (fee_structure_id, fee_head_id) DO NOTHING;

    -- 9. Seed Student Fee Dues Ledger
    -- Aarav: PAID (₹75,000 paid)
    INSERT INTO student_fee_dues (
        student_id, fee_structure_id, academic_year_id, semester_number,
        total_amount, paid_amount, due_amount, status, due_date
    ) VALUES (
        v_stud_aarav_id, v_fee_struct_id, v_year_id, 3,
        75000.00, 75000.00, 0.00, 'PAID', '2026-10-31'
    ) ON CONFLICT (student_id, fee_structure_id) DO NOTHING
    RETURNING id INTO v_due_aarav_id;

    -- Priya: PARTIAL (₹40,000 paid, ₹35,000 due)
    INSERT INTO student_fee_dues (
        student_id, fee_structure_id, academic_year_id, semester_number,
        total_amount, paid_amount, due_amount, status, due_date
    ) VALUES (
        v_stud_priya_id, v_fee_struct_id, v_year_id, 3,
        75000.00, 40000.00, 35000.00, 'PARTIAL', '2026-10-31'
    ) ON CONFLICT (student_id, fee_structure_id) DO NOTHING
    RETURNING id INTO v_due_priya_id;

    -- Rohan: PENDING (₹0 paid, ₹75,000 due)
    INSERT INTO student_fee_dues (
        student_id, fee_structure_id, academic_year_id, semester_number,
        total_amount, paid_amount, due_amount, status, due_date
    ) VALUES (
        v_stud_rohan_id, v_fee_struct_id, v_year_id, 3,
        75000.00, 0.00, 75000.00, 'PENDING', '2026-10-31'
    ) ON CONFLICT (student_id, fee_structure_id) DO NOTHING
    RETURNING id INTO v_due_rohan_id;

    -- Sneha: OVERDUE (₹0 paid, ₹75,000 due)
    INSERT INTO student_fee_dues (
        student_id, fee_structure_id, academic_year_id, semester_number,
        total_amount, paid_amount, due_amount, status, due_date
    ) VALUES (
        v_stud_sneha_id, v_fee_struct_id, v_year_id, 3,
        75000.00, 0.00, 75000.00, 'OVERDUE', '2026-10-15'
    ) ON CONFLICT (student_id, fee_structure_id) DO NOTHING
    RETURNING id INTO v_due_sneha_id;

    -- 10. Seed Fee Payment Records & Generated Receipts
    IF v_due_aarav_id IS NOT NULL AND v_stud_aarav_id IS NOT NULL THEN
        INSERT INTO fee_payments (
            student_fee_due_id, student_id, receipt_number, amount_paid, payment_date,
            payment_mode, transaction_reference, status, remarks
        ) VALUES (
            v_due_aarav_id, v_stud_aarav_id, 'REC-2026-1001', 75000.00, CURRENT_TIMESTAMP - INTERVAL '5 days',
            'UPI', 'UPI/2026/98712345678', 'SUCCESS', 'Full term fee cleared'
        ) ON CONFLICT (receipt_number) DO NOTHING;
    END IF;

    IF v_due_priya_id IS NOT NULL AND v_stud_priya_id IS NOT NULL THEN
        INSERT INTO fee_payments (
            student_fee_due_id, student_id, receipt_number, amount_paid, payment_date,
            payment_mode, transaction_reference, status, remarks
        ) VALUES (
            v_due_priya_id, v_stud_priya_id, 'REC-2026-1002', 40000.00, CURRENT_TIMESTAMP - INTERVAL '3 days',
            'NET_BANKING', 'HDFC00128912', 'SUCCESS', 'First installment payment'
        ) ON CONFLICT (receipt_number) DO NOTHING;
    END IF;

    -- 11. Seed Examination Terms
    SELECT id INTO v_exam_term_mid_id FROM exam_terms WHERE college_id = v_college_id AND name = 'Mid-Term Examination Fall 2026';
    IF v_exam_term_mid_id IS NULL THEN
        INSERT INTO exam_terms (
            college_id, academic_year_id, name, term_type, start_date, end_date, status
        ) VALUES (
            v_college_id, v_year_id, 'Mid-Term Examination Fall 2026', 'MID_TERM', '2026-10-10', '2026-10-20', 'COMPLETED'
        ) RETURNING id INTO v_exam_term_mid_id;
    END IF;

    SELECT id INTO v_exam_term_end_id FROM exam_terms WHERE college_id = v_college_id AND name = 'End-Term Comprehensive Finals 2026';
    IF v_exam_term_end_id IS NULL THEN
        INSERT INTO exam_terms (
            college_id, academic_year_id, name, term_type, start_date, end_date, status
        ) VALUES (
            v_college_id, v_year_id, 'End-Term Comprehensive Finals 2026', 'END_TERM', '2026-12-01', '2026-12-15', 'SCHEDULED'
        ) RETURNING id INTO v_exam_term_end_id;
    END IF;

    -- 12. Seed Course Exams
    INSERT INTO course_exams (
        exam_term_id, course_id, max_marks, passing_marks, exam_date, weightage
    ) VALUES (
        v_exam_term_mid_id, v_course_cs101_id, 50, 20, '2026-10-12', 30
    ) ON CONFLICT (exam_term_id, course_id) DO NOTHING
    RETURNING id INTO v_ce_cs101_id;
    IF v_ce_cs101_id IS NULL THEN SELECT id INTO v_ce_cs101_id FROM course_exams WHERE exam_term_id = v_exam_term_mid_id AND course_id = v_course_cs101_id; END IF;

    INSERT INTO course_exams (
        exam_term_id, course_id, max_marks, passing_marks, exam_date, weightage
    ) VALUES (
        v_exam_term_mid_id, v_course_cs102_id, 50, 20, '2026-10-14', 30
    ) ON CONFLICT (exam_term_id, course_id) DO NOTHING
    RETURNING id INTO v_ce_cs102_id;
    IF v_ce_cs102_id IS NULL THEN SELECT id INTO v_ce_cs102_id FROM course_exams WHERE exam_term_id = v_exam_term_mid_id AND course_id = v_course_cs102_id; END IF;

    INSERT INTO course_exams (
        exam_term_id, course_id, max_marks, passing_marks, exam_date, weightage
    ) VALUES (
        v_exam_term_mid_id, v_course_cs103_id, 50, 20, '2026-10-16', 30
    ) ON CONFLICT (exam_term_id, course_id) DO NOTHING
    RETURNING id INTO v_ce_cs103_id;
    IF v_ce_cs103_id IS NULL THEN SELECT id INTO v_ce_cs103_id FROM course_exams WHERE exam_term_id = v_exam_term_mid_id AND course_id = v_course_cs103_id; END IF;

    -- 13. Seed Student Exam Marks
    -- Aarav: CS101 (46/50 -> O, 10), CS102 (43/50 -> A+, 9), CS103 (45/50 -> O, 10)
    INSERT INTO student_exam_marks (course_exam_id, student_id, marks_obtained, is_absent, grade_point, grade_letter)
    VALUES
        (v_ce_cs101_id, v_stud_aarav_id, 46.00, FALSE, 10, 'O'),
        (v_ce_cs102_id, v_stud_aarav_id, 43.00, FALSE, 9, 'A+'),
        (v_ce_cs103_id, v_stud_aarav_id, 45.00, FALSE, 10, 'O')
    ON CONFLICT (course_exam_id, student_id) DO NOTHING;

    -- Priya: CS101 (39/50 -> A, 8), CS102 (41/50 -> A+, 9), CS103 (38/50 -> A, 8)
    INSERT INTO student_exam_marks (course_exam_id, student_id, marks_obtained, is_absent, grade_point, grade_letter)
    VALUES
        (v_ce_cs101_id, v_stud_priya_id, 39.00, FALSE, 8, 'A'),
        (v_ce_cs102_id, v_stud_priya_id, 41.00, FALSE, 9, 'A+'),
        (v_ce_cs103_id, v_stud_priya_id, 38.00, FALSE, 8, 'A')
    ON CONFLICT (course_exam_id, student_id) DO NOTHING;

    -- Rohan: CS101 (31/50 -> B+, 7), CS102 (28/50 -> B, 6), CS103 (33/50 -> B+, 7)
    INSERT INTO student_exam_marks (course_exam_id, student_id, marks_obtained, is_absent, grade_point, grade_letter)
    VALUES
        (v_ce_cs101_id, v_stud_rohan_id, 31.00, FALSE, 7, 'B+'),
        (v_ce_cs102_id, v_stud_rohan_id, 28.00, FALSE, 6, 'B'),
        (v_ce_cs103_id, v_stud_rohan_id, 33.00, FALSE, 7, 'B+')
    ON CONFLICT (course_exam_id, student_id) DO NOTHING;

    -- 14. Seed Student SGPA / CGPA Summary Records
    INSERT INTO student_sgpa_records (
        student_id, program_id, academic_year_id, semester_number, total_credits, earned_credits, sgpa, cgpa, status
    ) VALUES
        (v_stud_aarav_id, v_prog_id, v_year_id, 3, 20, 20, 9.67, 9.42, 'PASS'),
        (v_stud_priya_id, v_prog_id, v_year_id, 3, 20, 20, 8.33, 8.25, 'PASS'),
        (v_stud_rohan_id, v_prog_id, v_year_id, 3, 20, 20, 6.67, 6.80, 'PASS')
    ON CONFLICT (student_id, academic_year_id, semester_number) DO NOTHING;

END $$;
