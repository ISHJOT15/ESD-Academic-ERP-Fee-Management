package edu.iiitb.academicerp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.iiitb.academicerp.entity.Bill;
import edu.iiitb.academicerp.entity.Department;
import edu.iiitb.academicerp.entity.Domain;
import edu.iiitb.academicerp.entity.Employee;
import edu.iiitb.academicerp.entity.Student;
import edu.iiitb.academicerp.entity.StudentBill;
import edu.iiitb.academicerp.entity.StudentPayment;
import edu.iiitb.academicerp.exception.InvalidOAuthTokenException;
import edu.iiitb.academicerp.repository.BillRepository;
import edu.iiitb.academicerp.repository.DepartmentRepository;
import edu.iiitb.academicerp.repository.DomainRepository;
import edu.iiitb.academicerp.repository.EmployeeRepository;
import edu.iiitb.academicerp.repository.StudentBillRepository;
import edu.iiitb.academicerp.repository.StudentPaymentRepository;
import edu.iiitb.academicerp.repository.StudentRepository;
import edu.iiitb.academicerp.security.GoogleTokenVerifier;
import edu.iiitb.academicerp.security.VerifiedGoogleUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicErpFeeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DomainRepository domainRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private StudentBillRepository studentBillRepository;

    @Autowired
    private StudentPaymentRepository studentPaymentRepository;

    @MockBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Domain cseDomain;
    private Domain emptyDomain;
    private Student studentOne;
    private Student studentTwo;
    private Bill sharedBill;
    private StudentBill studentOneSharedAssignment;
    private StudentBill studentTwoSharedAssignment;

    @BeforeEach
    void setUp() {
        studentPaymentRepository.deleteAll();
        studentBillRepository.deleteAll();
        billRepository.deleteAll();
        studentRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
        domainRepository.deleteAll();

        Department accounts = departmentRepository.save(
                Department.builder().name("Accounts").capacity(20).build()
        );
        Department adminDept = departmentRepository.save(
                Department.builder().name("Admin").capacity(20).build()
        );

        employeeRepository.save(Employee.builder()
                .firstName("Ishjot")
                .lastName("Makker")
                .email("m.ishjot@gmail.com")
                .title("Senior Accounts Officer")
                .photographPath("/images/emp1.png")
                .department(accounts)
                .build());

        employeeRepository.save(Employee.builder()
                .firstName("Rohan")
                .lastName("Verma")
                .email("rohan.admin@iiitb.ac.in")
                .title("Admin Coordinator")
                .photographPath("/images/emp2.png")
                .department(adminDept)
                .build());

        cseDomain = domainRepository.save(Domain.builder()
                .program("MTech CSE")
                .batch("2026")
                .capacity(120)
                .qualification("B.Tech")
                .build());

        emptyDomain = domainRepository.save(Domain.builder()
                .program("PhD AI")
                .batch("2026")
                .capacity(10)
                .qualification("M.Tech")
                .build());

        studentOne = studentRepository.save(Student.builder()
                .rollNumber("MT2026038")
                .firstName("Ishjot")
                .lastName("Student")
                .email("singhmakker.ishjot@gmail.com")
                .photographPath("/images/s1.png")
                .cgpa(new BigDecimal("9.10"))
                .totalCredits(16)
                .graduationYear(2028)
                .domain(cseDomain)
                .build());

        studentTwo = studentRepository.save(Student.builder()
                .rollNumber("MT2026011")
                .firstName("Anurag")
                .lastName("Sharma")
                .email("anurag.sharma@iiitb.ac.in")
                .photographPath("/images/s2.png")
                .cgpa(new BigDecimal("8.75"))
                .totalCredits(16)
                .graduationYear(2028)
                .domain(cseDomain)
                .build());

        sharedBill = billRepository.save(Bill.builder()
                .description("Term 1 Tuition Fee")
                .amount(new BigDecimal("185000.00"))
                .billDate(LocalDate.of(2026, 8, 1))
                .deadline(LocalDate.of(2026, 8, 31))
                .build());

        studentOneSharedAssignment = studentBillRepository.save(
                StudentBill.builder().student(studentOne).bill(sharedBill).build()
        );
        studentTwoSharedAssignment = studentBillRepository.save(
                StudentBill.builder().student(studentTwo).bill(sharedBill).build()
        );

        studentPaymentRepository.save(StudentPayment.builder()
                .student(studentOne)
                .bill(sharedBill)
                .description("Installment 1")
                .amount(new BigDecimal("100000.00"))
                .paymentDate(LocalDate.of(2026, 8, 15))
                .build());
    }

    private String loginAs(String mockToken, String email, String name) throws Exception {
        when(googleTokenVerifier.verify(mockToken))
                .thenReturn(new VerifiedGoogleUser(email, name, "https://example.com/pic.png", true));

        MvcResult res = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + mockToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void googleOAuthAndRbacEnforcesAdminAndNormalUserRoles() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/student-bills"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Invalid Google token -> 401 (never 500)
        when(googleTokenVerifier.verify("bad-google-token"))
                .thenThrow(new InvalidOAuthTokenException("Invalid Google ID token"));
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"bad-google-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid Google ID token"));

        // Non-Accounts employee -> USER role, blocked from /api/admin/** with 403
        String nonAccountsToken = loginAs("non-accounts-tok", "rohan.admin@iiitb.ac.in", "Rohan Verma");
        mockMvc.perform(get("/api/admin/student-bills")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAccountsToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Student Normal User -> USER role, can view own fees, blocked from Admin CRUD
        String studentToken = loginAs("student-tok", "singhmakker.ishjot@gmail.com", "Ishjot Student");
        mockMvc.perform(get("/api/my/fees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.student.rollNumber").value("MT2026038"))
                .andExpect(jsonPath("$.totalPaid").value(100000.00))
                .andExpect(jsonPath("$.totalPending").value(85000.00));

        mockMvc.perform(post("/api/admin/fees/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Accounts employee -> ADMIN role
        String adminToken = loginAs("admin-tok", "m.ishjot@gmail.com", "Ishjot Makker");
        mockMvc.perform(get("/api/admin/student-bills")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void adminCanCreateReadUpdateAndDeleteStudentAndDomainFees() throws Exception {
        String adminToken = loginAs("admin-tok", "m.ishjot@gmail.com", "Ishjot Makker");

        // 1. Create individual student fee
        String createStudentPayload = """
                {
                  "studentId": %d,
                  "description": "Library Late Fine",
                  "amount": 1500.00,
                  "billDate": "2026-09-01",
                  "deadline": "2026-09-20"
                }
                """.formatted(studentTwo.getStudentId());

        MvcResult createdStudentRes = mockMvc.perform(post("/api/admin/fees/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createStudentPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rollNumber").value("MT2026011"))
                .andExpect(jsonPath("$.amount").value(1500.00))
                .andExpect(jsonPath("$.paymentStatus").value("UNPAID"))
                .andReturn();

        long createdStudentBillId = objectMapper
                .readTree(createdStudentRes.getResponse().getContentAsString())
                .get("studentBillId").asLong();

        // 2. Create domain fee (adds to both students in MTech CSE)
        String createDomainPayload = """
                {
                  "domainId": %d,
                  "description": "Convocation & Alumni Fund",
                  "amount": 5000.00,
                  "billDate": "2026-10-01",
                  "deadline": "2026-10-31"
                }
                """.formatted(cseDomain.getDomainId());

        MvcResult createdDomainRes = mockMvc.perform(post("/api/admin/fees/domain")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createDomainPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignedCount").value(2))
                .andExpect(jsonPath("$.studentBills.length()").value(2))
                .andReturn();

        long domainBillId = objectMapper
                .readTree(createdDomainRes.getResponse().getContentAsString())
                .get("billId").asLong();

        // 3. Update single student on shared domain bill with THIS_STUDENT_ONLY (splits cleanly)
        String updateSinglePayload = """
                {
                  "description": "Term 1 Tuition Fee (Scholarship Adjusted)",
                  "amount": 150000.00,
                  "billDate": "2026-08-01",
                  "deadline": "2026-09-10",
                  "scope": "THIS_STUDENT_ONLY"
                }
                """;

        mockMvc.perform(put("/api/admin/student-bills/" + studentOneSharedAssignment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateSinglePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(150000.00))
                .andExpect(jsonPath("$.paidAmount").value(100000.00))
                .andExpect(jsonPath("$.remainingAmount").value(50000.00))
                .andExpect(jsonPath("$.sharedBill").value(false));

        // Verify studentTwo still has original shared amount 185000.00
        mockMvc.perform(get("/api/admin/student-bills/" + studentTwoSharedAssignment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(185000.00));

        // 4. Delete individual unpaid student fee
        mockMvc.perform(delete("/api/admin/student-bills/" + createdStudentBillId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // 5. Delete unpaid domain bill
        mockMvc.perform(delete("/api/admin/bills/" + domainBillId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(billRepository.findById(domainBillId)).isEmpty();
    }

    @Test
    void expectedValidationAndBusinessExceptionsNeverReturn500() throws Exception {
        String adminToken = loginAs("admin-tok", "m.ishjot@gmail.com", "Ishjot Makker");

        // Blank / negative validation -> 400
        mockMvc.perform(post("/api/admin/fees/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": %d,
                                  "description": "",
                                  "amount": -50,
                                  "billDate": "2026-09-01",
                                  "deadline": "2026-09-10"
                                }
                                """.formatted(studentOne.getStudentId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Deadline before billDate -> 400
        mockMvc.perform(post("/api/admin/fees/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": %d,
                                  "description": "Invalid Date Fee",
                                  "amount": 1000,
                                  "billDate": "2026-09-15",
                                  "deadline": "2026-09-01"
                                }
                                """.formatted(studentOne.getStudentId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Deadline date cannot be earlier than bill date."));

        // Non-existent student -> 404
        mockMvc.perform(post("/api/admin/fees/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": 99999,
                                  "description": "Missing Student Fee",
                                  "amount": 1000,
                                  "billDate": "2026-09-01",
                                  "deadline": "2026-09-10"
                                }
                                """))
                .andExpect(status().isNotFound());

        // Empty domain -> 409 Conflict
        mockMvc.perform(post("/api/admin/fees/domain")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "domainId": %d,
                                  "description": "Empty Domain Fee",
                                  "amount": 1000,
                                  "billDate": "2026-09-01",
                                  "deadline": "2026-09-10"
                                }
                                """.formatted(emptyDomain.getDomainId())))
                .andExpect(status().isConflict());

        // Update amount below already paid (100000.00 paid) -> 409 Conflict
        mockMvc.perform(put("/api/admin/student-bills/" + studentOneSharedAssignment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Too Low",
                                  "amount": 50000.00,
                                  "billDate": "2026-08-01",
                                  "deadline": "2026-08-31",
                                  "scope": "THIS_STUDENT_ONLY"
                                }
                                """))
                .andExpect(status().isConflict());

        // Delete fee with recorded payment -> 409 Conflict
        mockMvc.perform(delete("/api/admin/student-bills/" + studentOneSharedAssignment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Duplicate bill assignment -> 409 Conflict
        mockMvc.perform(post("/api/admin/bills/" + sharedBill.getId() + "/assign-student/" + studentOne.getStudentId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Malformed parameter type -> 400 Bad Request
        mockMvc.perform(get("/api/admin/student-bills/not-a-number")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }
}
