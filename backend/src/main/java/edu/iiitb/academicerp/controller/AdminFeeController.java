package edu.iiitb.academicerp.controller;

import edu.iiitb.academicerp.dto.BillSummaryResponse;
import edu.iiitb.academicerp.dto.CreateDomainFeeRequest;
import edu.iiitb.academicerp.dto.CreateStudentFeeRequest;
import edu.iiitb.academicerp.dto.DomainFeeAssignmentResponse;
import edu.iiitb.academicerp.dto.DomainResponse;
import edu.iiitb.academicerp.dto.StudentBillResponse;
import edu.iiitb.academicerp.dto.StudentSummaryResponse;
import edu.iiitb.academicerp.dto.UpdateBillRequest;
import edu.iiitb.academicerp.dto.UpdateStudentFeeRequest;
import edu.iiitb.academicerp.service.FeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFeeController {

    private final FeeService feeService;

    public AdminFeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping("/domains")
    public ResponseEntity<List<DomainResponse>> listDomains() {
        return ResponseEntity.ok(feeService.listDomains());
    }

    @GetMapping("/students")
    public ResponseEntity<List<StudentSummaryResponse>> listStudents(
            @RequestParam(required = false) Long domainId,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(feeService.listStudents(domainId, search));
    }

    @GetMapping("/bills")
    public ResponseEntity<List<BillSummaryResponse>> listBills() {
        return ResponseEntity.ok(feeService.listBills());
    }

    @GetMapping("/student-bills")
    public ResponseEntity<List<StudentBillResponse>> listStudentBills(
            @RequestParam(required = false) Long domainId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long billId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(feeService.listStudentBills(domainId, studentId, billId, status, search));
    }

    @GetMapping("/student-bills/{studentBillId}")
    public ResponseEntity<StudentBillResponse> getStudentBill(@PathVariable Long studentBillId) {
        return ResponseEntity.ok(feeService.getStudentBill(studentBillId));
    }

    @PostMapping("/fees/student")
    public ResponseEntity<StudentBillResponse> createStudentFee(@Valid @RequestBody CreateStudentFeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.createStudentFee(request));
    }

    @PostMapping("/fees/domain")
    public ResponseEntity<DomainFeeAssignmentResponse> createDomainFee(
            @Valid @RequestBody CreateDomainFeeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.createDomainFee(request));
    }

    @PostMapping("/bills/{billId}/assign-student/{studentId}")
    public ResponseEntity<StudentBillResponse> assignBillToStudent(
            @PathVariable Long billId,
            @PathVariable Long studentId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.assignExistingBillToStudent(billId, studentId));
    }

    @PutMapping("/student-bills/{studentBillId}")
    public ResponseEntity<StudentBillResponse> updateStudentFee(
            @PathVariable Long studentBillId,
            @Valid @RequestBody UpdateStudentFeeRequest request
    ) {
        return ResponseEntity.ok(feeService.updateStudentFee(studentBillId, request));
    }

    @PutMapping("/bills/{billId}")
    public ResponseEntity<BillSummaryResponse> updateBill(
            @PathVariable Long billId,
            @Valid @RequestBody UpdateBillRequest request
    ) {
        return ResponseEntity.ok(feeService.updateBill(billId, request));
    }

    @DeleteMapping("/student-bills/{studentBillId}")
    public ResponseEntity<Void> deleteStudentBill(@PathVariable Long studentBillId) {
        feeService.deleteStudentBill(studentBillId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/bills/{billId}")
    public ResponseEntity<Void> deleteBill(@PathVariable Long billId) {
        feeService.deleteBill(billId);
        return ResponseEntity.noContent().build();
    }
}
