package edu.iiitb.academicerp.service;

import edu.iiitb.academicerp.dto.BillSummaryResponse;
import edu.iiitb.academicerp.dto.CreateDomainFeeRequest;
import edu.iiitb.academicerp.dto.CreateStudentFeeRequest;
import edu.iiitb.academicerp.dto.DomainFeeAssignmentResponse;
import edu.iiitb.academicerp.dto.DomainResponse;
import edu.iiitb.academicerp.dto.MyFeesOverviewResponse;
import edu.iiitb.academicerp.dto.StudentBillResponse;
import edu.iiitb.academicerp.dto.StudentSummaryResponse;
import edu.iiitb.academicerp.dto.UpdateBillRequest;
import edu.iiitb.academicerp.dto.UpdateStudentFeeRequest;
import edu.iiitb.academicerp.dto.UpdateStudentFeeRequest.UpdateScope;
import edu.iiitb.academicerp.entity.Bill;
import edu.iiitb.academicerp.entity.Domain;
import edu.iiitb.academicerp.entity.Student;
import edu.iiitb.academicerp.entity.StudentBill;
import edu.iiitb.academicerp.entity.StudentPayment;
import edu.iiitb.academicerp.exception.FeeConflictException;
import edu.iiitb.academicerp.exception.InvalidFeeDataException;
import edu.iiitb.academicerp.exception.ResourceNotFoundException;
import edu.iiitb.academicerp.repository.BillRepository;
import edu.iiitb.academicerp.repository.DomainRepository;
import edu.iiitb.academicerp.repository.StudentBillRepository;
import edu.iiitb.academicerp.repository.StudentPaymentRepository;
import edu.iiitb.academicerp.repository.StudentRepository;
import edu.iiitb.academicerp.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FeeService {

    private final DomainRepository domainRepository;
    private final StudentRepository studentRepository;
    private final BillRepository billRepository;
    private final StudentBillRepository studentBillRepository;
    private final StudentPaymentRepository studentPaymentRepository;
    private final AuthService authService;

    public FeeService(
            DomainRepository domainRepository,
            StudentRepository studentRepository,
            BillRepository billRepository,
            StudentBillRepository studentBillRepository,
            StudentPaymentRepository studentPaymentRepository,
            AuthService authService
    ) {
        this.domainRepository = domainRepository;
        this.studentRepository = studentRepository;
        this.billRepository = billRepository;
        this.studentBillRepository = studentBillRepository;
        this.studentPaymentRepository = studentPaymentRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<DomainResponse> listDomains() {
        return domainRepository.findAllByOrderByProgramAscBatchAsc().stream()
                .map(d -> new DomainResponse(
                        d.getDomainId(),
                        d.getProgram(),
                        d.getBatch(),
                        d.getCapacity(),
                        d.getQualification(),
                        studentRepository.countByDomain_DomainId(d.getDomainId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryResponse> listStudents(Long domainId, String search) {
        List<Student> students = domainId != null
                ? studentRepository.findByDomainIdWithDomain(domainId)
                : studentRepository.findAllWithDomainOrderByRollNumberAsc();

        String normalizedSearch = normalizeSearch(search);
        return students.stream()
                .filter(s -> normalizedSearch == null || matchesStudentSearch(s, normalizedSearch))
                .map(this::toStudentSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BillSummaryResponse> listBills() {
        List<Bill> bills = billRepository.findAllByOrderByBillDateDescIdDesc();
        List<StudentBill> allAssignments = studentBillRepository.findAllWithDetails();
        Map<Long, Long> assignmentCountByBill = allAssignments.stream()
                .collect(Collectors.groupingBy(sb -> sb.getBill().getId(), Collectors.counting()));

        Map<Long, BigDecimal> paidByBill = new HashMap<>();
        for (Object[] row : studentPaymentRepository.sumPaidGroupedByStudentAndBill()) {
            Long billId = ((Number) row[1]).longValue();
            BigDecimal sum = (BigDecimal) row[2];
            paidByBill.merge(billId, sum, BigDecimal::add);
        }

        return bills.stream()
                .map(b -> {
                    long count = assignmentCountByBill.getOrDefault(b.getId(), 0L);
                    BigDecimal totalBilled = b.getAmount().multiply(BigDecimal.valueOf(count));
                    BigDecimal totalPaid = paidByBill.getOrDefault(b.getId(), BigDecimal.ZERO);
                    return new BillSummaryResponse(
                            b.getId(),
                            b.getDescription(),
                            b.getAmount(),
                            b.getBillDate(),
                            b.getDeadline(),
                            count,
                            totalBilled,
                            totalPaid
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentBillResponse> listStudentBills(
            Long domainId,
            Long studentId,
            Long billId,
            String status,
            String search
    ) {
        List<StudentBill> rows = studentBillRepository.findAllWithDetails();
        Map<String, BigDecimal> paidLookup = buildPaidLookup();
        Map<Long, Long> billCounts = rows.stream()
                .collect(Collectors.groupingBy(sb -> sb.getBill().getId(), Collectors.counting()));

        String normalizedSearch = normalizeSearch(search);
        String normalizedStatus = status != null && !status.isBlank() ? status.trim().toUpperCase() : null;

        return rows.stream()
                .filter(sb -> domainId == null || sb.getStudent().getDomain().getDomainId().equals(domainId))
                .filter(sb -> studentId == null || sb.getStudent().getStudentId().equals(studentId))
                .filter(sb -> billId == null || sb.getBill().getId().equals(billId))
                .map(sb -> toStudentBillResponse(
                        sb,
                        paidLookup.getOrDefault(paymentKey(sb.getStudent().getStudentId(), sb.getBill().getId()), BigDecimal.ZERO),
                        billCounts.getOrDefault(sb.getBill().getId(), 1L)
                ))
                .filter(dto -> normalizedStatus == null || matchesStatusFilter(dto, normalizedStatus))
                .filter(dto -> normalizedSearch == null || matchesFeeSearch(dto, normalizedSearch))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentBillResponse getStudentBill(Long studentBillId) {
        StudentBill sb = findStudentBillOrThrow(studentBillId);
        return buildSingleStudentBillResponse(sb);
    }

    @Transactional
    public StudentBillResponse createStudentFee(CreateStudentFeeRequest request) {
        validateDates(request.billDate(), request.deadline());

        Student student = studentRepository.findByIdWithDomain(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + request.studentId()));

        Bill bill = billRepository.save(Bill.builder()
                .description(request.description().trim())
                .amount(request.amount())
                .billDate(request.billDate())
                .deadline(request.deadline())
                .build());

        StudentBill studentBill = studentBillRepository.save(StudentBill.builder()
                .student(student)
                .bill(bill)
                .build());

        return toStudentBillResponse(studentBill, BigDecimal.ZERO, 1L);
    }

    @Transactional
    public DomainFeeAssignmentResponse createDomainFee(CreateDomainFeeRequest request) {
        validateDates(request.billDate(), request.deadline());

        Domain domain = domainRepository.findById(request.domainId())
                .orElseThrow(() -> new ResourceNotFoundException("Domain not found with ID: " + request.domainId()));

        List<Student> students = studentRepository.findByDomainIdWithDomain(domain.getDomainId());
        if (students.isEmpty()) {
            throw new FeeConflictException(
                    "Cannot assign fee to domain '" + domain.getProgram() + " (" + domain.getBatch()
                            + ")': no students are currently enrolled in this domain."
            );
        }

        Bill bill = billRepository.save(Bill.builder()
                .description(request.description().trim())
                .amount(request.amount())
                .billDate(request.billDate())
                .deadline(request.deadline())
                .build());

        List<StudentBill> assignments = new ArrayList<>(students.size());
        for (Student student : students) {
            assignments.add(StudentBill.builder().student(student).bill(bill).build());
        }
        List<StudentBill> savedAssignments = studentBillRepository.saveAll(assignments);

        long count = savedAssignments.size();
        List<StudentBillResponse> responses = savedAssignments.stream()
                .map(sb -> toStudentBillResponse(sb, BigDecimal.ZERO, count))
                .toList();

        return new DomainFeeAssignmentResponse(
                bill.getId(),
                domain.getDomainId(),
                domain.getProgram(),
                domain.getBatch(),
                bill.getDescription(),
                bill.getAmount(),
                bill.getBillDate(),
                bill.getDeadline(),
                savedAssignments.size(),
                responses
        );
    }

    @Transactional
    public StudentBillResponse assignExistingBillToStudent(Long billId, Long studentId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with ID: " + billId));
        Student student = studentRepository.findByIdWithDomain(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));

        if (studentBillRepository.existsByStudent_StudentIdAndBill_Id(studentId, billId)) {
            throw new FeeConflictException(
                    "Bill '" + bill.getDescription() + "' is already assigned to student " + student.getRollNumber()
            );
        }

        StudentBill saved = studentBillRepository.save(StudentBill.builder()
                .student(student)
                .bill(bill)
                .build());

        return buildSingleStudentBillResponse(saved);
    }

    @Transactional
    public StudentBillResponse updateStudentFee(Long studentBillId, UpdateStudentFeeRequest request) {
        validateDates(request.billDate(), request.deadline());

        StudentBill studentBill = findStudentBillOrThrow(studentBillId);
        Bill currentBill = studentBill.getBill();
        Student student = studentBill.getStudent();
        long assignedCount = studentBillRepository.countByBill_Id(currentBill.getId());

        UpdateScope scope = request.scope() != null ? request.scope() : UpdateScope.THIS_STUDENT_ONLY;

        if (scope == UpdateScope.ALL_STUDENTS_ON_BILL || assignedCount <= 1) {
            validateAmountAgainstAllBillPayments(currentBill.getId(), request.amount());
            currentBill.setDescription(request.description().trim());
            currentBill.setAmount(request.amount());
            currentBill.setBillDate(request.billDate());
            currentBill.setDeadline(request.deadline());
            billRepository.save(currentBill);
            return buildSingleStudentBillResponse(studentBill);
        }

        BigDecimal studentPaid = studentPaymentRepository.sumPaidByStudentAndBill(
                student.getStudentId(),
                currentBill.getId()
        );
        if (request.amount().compareTo(studentPaid) < 0) {
            throw new FeeConflictException(
                    "Updated fee amount (" + request.amount() + ") cannot be less than amount already paid ("
                            + studentPaid + ") by " + student.getRollNumber() + "."
            );
        }

        Bill splitBill = billRepository.save(Bill.builder()
                .description(request.description().trim())
                .amount(request.amount())
                .billDate(request.billDate())
                .deadline(request.deadline())
                .build());

        // Keep any existing payments by this student linked to their updated bill
        List<StudentPayment> studentPayments = studentPaymentRepository
                .findByStudentIdWithBill(student.getStudentId()).stream()
                .filter(p -> p.getBill().getId().equals(currentBill.getId()))
                .toList();
        if (!studentPayments.isEmpty()) {
            studentPayments.forEach(p -> p.setBill(splitBill));
            studentPaymentRepository.saveAll(studentPayments);
        }

        studentBill.setBill(splitBill);
        StudentBill updated = studentBillRepository.save(studentBill);
        return toStudentBillResponse(updated, studentPaid, 1L);
    }

    @Transactional
    public BillSummaryResponse updateBill(Long billId, UpdateBillRequest request) {
        validateDates(request.billDate(), request.deadline());

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with ID: " + billId));

        validateAmountAgainstAllBillPayments(billId, request.amount());

        bill.setDescription(request.description().trim());
        bill.setAmount(request.amount());
        bill.setBillDate(request.billDate());
        bill.setDeadline(request.deadline());
        Bill saved = billRepository.save(bill);

        long count = studentBillRepository.countByBill_Id(billId);
        BigDecimal totalPaid = studentPaymentRepository.sumPaidByBill(billId);
        return new BillSummaryResponse(
                saved.getId(),
                saved.getDescription(),
                saved.getAmount(),
                saved.getBillDate(),
                saved.getDeadline(),
                count,
                saved.getAmount().multiply(BigDecimal.valueOf(count)),
                totalPaid
        );
    }

    @Transactional
    public void deleteStudentBill(Long studentBillId) {
        StudentBill studentBill = findStudentBillOrThrow(studentBillId);
        Long studentId = studentBill.getStudent().getStudentId();
        Long billId = studentBill.getBill().getId();

        if (studentPaymentRepository.existsByStudent_StudentIdAndBill_Id(studentId, billId)) {
            BigDecimal paid = studentPaymentRepository.sumPaidByStudentAndBill(studentId, billId);
            throw new FeeConflictException(
                    "Cannot delete fee for " + studentBill.getStudent().getRollNumber()
                            + ": payments totaling " + paid + " have already been recorded."
            );
        }

        studentBillRepository.delete(studentBill);
        studentBillRepository.flush();

        if (studentBillRepository.countByBill_Id(billId) == 0
                && !studentPaymentRepository.existsByBill_Id(billId)) {
            billRepository.deleteById(billId);
        }
    }

    @Transactional
    public void deleteBill(Long billId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with ID: " + billId));

        if (studentPaymentRepository.existsByBill_Id(billId)) {
            throw new FeeConflictException(
                    "Cannot delete bill '" + bill.getDescription()
                            + "' because one or more student payments have already been recorded."
            );
        }

        studentBillRepository.deleteByBill_Id(billId);
        studentBillRepository.flush();
        billRepository.delete(bill);
    }

    @Transactional(readOnly = true)
    public MyFeesOverviewResponse getMyFeesOverview(AuthenticatedUserPrincipal principal) {
        var userDto = authService.toUserResponse(principal);
        if (principal.studentId() == null) {
            return new MyFeesOverviewResponse(
                    userDto,
                    null,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    List.of(),
                    List.of()
            );
        }

        Student student = studentRepository.findByIdWithDomain(principal.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));

        List<StudentBill> studentBills = studentBillRepository.findByStudentIdWithDetails(student.getStudentId());
        List<StudentPayment> payments = studentPaymentRepository.findByStudentIdWithBill(student.getStudentId());

        Map<Long, BigDecimal> paidByBill = new HashMap<>();
        for (StudentPayment payment : payments) {
            paidByBill.merge(payment.getBill().getId(), payment.getAmount(), BigDecimal::add);
        }

        List<StudentBillResponse> billResponses = studentBills.stream()
                .map(sb -> toStudentBillResponse(
                        sb,
                        paidByBill.getOrDefault(sb.getBill().getId(), BigDecimal.ZERO),
                        studentBillRepository.countByBill_Id(sb.getBill().getId())
                ))
                .toList();

        BigDecimal totalBilled = billResponses.stream()
                .map(StudentBillResponse::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = billResponses.stream()
                .map(StudentBillResponse::paidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPending = billResponses.stream()
                .map(StudentBillResponse::remainingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<MyFeesOverviewResponse.PaymentItem> paymentItems = payments.stream()
                .map(p -> new MyFeesOverviewResponse.PaymentItem(
                        p.getId(),
                        p.getBill().getId(),
                        p.getBill().getDescription(),
                        p.getDescription(),
                        p.getAmount(),
                        p.getPaymentDate()
                ))
                .toList();

        return new MyFeesOverviewResponse(
                userDto,
                toStudentSummary(student),
                totalBilled,
                totalPaid,
                totalPending,
                billResponses,
                paymentItems
        );
    }

    private StudentBill findStudentBillOrThrow(Long studentBillId) {
        return studentBillRepository.findByIdWithDetails(studentBillId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee assignment not found with ID: " + studentBillId));
    }

    private void validateDates(LocalDate billDate, LocalDate deadline) {
        if (billDate == null || deadline == null) {
            throw new InvalidFeeDataException("Both billDate and deadline are required.");
        }
        if (deadline.isBefore(billDate)) {
            throw new InvalidFeeDataException("Deadline date cannot be earlier than bill date.");
        }
    }

    private void validateAmountAgainstAllBillPayments(Long billId, BigDecimal newAmount) {
        List<StudentBill> assignments = studentBillRepository.findByBillIdWithDetails(billId);
        for (StudentBill sb : assignments) {
            BigDecimal paid = studentPaymentRepository.sumPaidByStudentAndBill(
                    sb.getStudent().getStudentId(),
                    billId
            );
            if (newAmount.compareTo(paid) < 0) {
                throw new FeeConflictException(
                        "Cannot reduce bill amount to " + newAmount + ": student "
                                + sb.getStudent().getRollNumber() + " has already paid " + paid + "."
                );
            }
        }
    }

    private StudentBillResponse buildSingleStudentBillResponse(StudentBill sb) {
        BigDecimal paid = studentPaymentRepository.sumPaidByStudentAndBill(
                sb.getStudent().getStudentId(),
                sb.getBill().getId()
        );
        long assignedCount = studentBillRepository.countByBill_Id(sb.getBill().getId());
        return toStudentBillResponse(sb, paid, assignedCount);
    }

    private StudentBillResponse toStudentBillResponse(StudentBill sb, BigDecimal paidAmount, long assignedCount) {
        Student s = sb.getStudent();
        Domain d = s.getDomain();
        Bill b = sb.getBill();

        BigDecimal safePaid = paidAmount == null ? BigDecimal.ZERO : paidAmount;
        BigDecimal remaining = b.getAmount().subtract(safePaid).max(BigDecimal.ZERO);
        String paymentStatus;
        if (safePaid.compareTo(b.getAmount()) >= 0) {
            paymentStatus = "PAID";
        } else if (safePaid.compareTo(BigDecimal.ZERO) > 0) {
            paymentStatus = "PARTIAL";
        } else {
            paymentStatus = "UNPAID";
        }
        boolean overdue = !"PAID".equals(paymentStatus) && b.getDeadline().isBefore(LocalDate.now());

        return new StudentBillResponse(
                sb.getId(),
                b.getId(),
                s.getStudentId(),
                s.getRollNumber(),
                s.getFullName(),
                s.getEmail(),
                d.getDomainId(),
                d.getProgram(),
                d.getBatch(),
                b.getDescription(),
                b.getAmount(),
                safePaid,
                remaining,
                b.getBillDate(),
                b.getDeadline(),
                paymentStatus,
                overdue,
                assignedCount > 1,
                assignedCount
        );
    }

    private StudentSummaryResponse toStudentSummary(Student s) {
        Domain d = s.getDomain();
        return new StudentSummaryResponse(
                s.getStudentId(),
                s.getRollNumber(),
                s.getFirstName(),
                s.getLastName(),
                s.getFullName(),
                s.getEmail(),
                s.getPhotographPath(),
                s.getCgpa(),
                s.getTotalCredits(),
                s.getGraduationYear(),
                d.getDomainId(),
                d.getProgram(),
                d.getBatch()
        );
    }

    private Map<String, BigDecimal> buildPaidLookup() {
        Map<String, BigDecimal> map = new HashMap<>();
        for (Object[] row : studentPaymentRepository.sumPaidGroupedByStudentAndBill()) {
            Long studentId = ((Number) row[0]).longValue();
            Long billId = ((Number) row[1]).longValue();
            BigDecimal sum = (BigDecimal) row[2];
            map.put(paymentKey(studentId, billId), sum);
        }
        return map;
    }

    private static String paymentKey(Long studentId, Long billId) {
        return studentId + ":" + billId;
    }

    private static String normalizeSearch(String search) {
        if (search == null) return null;
        String trimmed = search.trim().toLowerCase();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static boolean matchesStudentSearch(Student s, String q) {
        return s.getRollNumber().toLowerCase().contains(q)
                || s.getFullName().toLowerCase().contains(q)
                || s.getEmail().toLowerCase().contains(q)
                || s.getDomain().getProgram().toLowerCase().contains(q);
    }

    private static boolean matchesFeeSearch(StudentBillResponse dto, String q) {
        return dto.rollNumber().toLowerCase().contains(q)
                || dto.studentName().toLowerCase().contains(q)
                || dto.studentEmail().toLowerCase().contains(q)
                || dto.description().toLowerCase().contains(q)
                || dto.domainProgram().toLowerCase().contains(q);
    }

    private static boolean matchesStatusFilter(StudentBillResponse dto, String status) {
        if ("OVERDUE".equals(status)) {
            return dto.overdue();
        }
        return dto.paymentStatus().equalsIgnoreCase(status);
    }
}
