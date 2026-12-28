package in.college.erp.modules.fees.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.fees.dto.ApplyDueAdjustmentRequest;
import in.college.erp.modules.fees.dto.CollectFeePaymentRequest;
import in.college.erp.modules.fees.dto.CreateFeeStructureRequest;
import in.college.erp.modules.fees.dto.CreateInstallmentPlanRequest;
import in.college.erp.modules.fees.dto.FeeHeadDto;
import in.college.erp.modules.fees.dto.FeeInstallmentDto;
import in.college.erp.modules.fees.dto.FeePaymentDto;
import in.college.erp.modules.fees.dto.FeeReceiptDto;
import in.college.erp.modules.fees.dto.FeeStatsDto;
import in.college.erp.modules.fees.dto.FeeStructureDto;
import in.college.erp.modules.fees.dto.RefundPaymentRequest;
import in.college.erp.modules.fees.dto.StudentFeeDueDto;
import in.college.erp.modules.fees.dto.VerifyPaymentRequest;
import in.college.erp.modules.fees.service.FeeReceiptPdfService;
import in.college.erp.modules.fees.service.FeeService;
import in.college.erp.modules.fees.repository.StudentFeeDueRepository;
import in.college.erp.modules.fees.repository.FeePaymentRepository;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.service.StudentAccessGuard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/fees")
@RequiredArgsConstructor
@Tag(name = "Fees & Billing Management", description = "Endpoints for fee structures, student dues ledger, payment collections, and instant PDF receipts.")
@SecurityRequirement(name = "BearerAuth")
public class FeeController {

    private final FeeService feeService;
    private final FeeReceiptPdfService feeReceiptPdfService;
    private final StudentFeeDueRepository studentFeeDueRepository;
    private final FeePaymentRepository feePaymentRepository;
    private final InstitutionIsolationService isolationService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping("/heads")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Fee Heads", description = "List fee categories/heads for a college.")
    public ResponseEntity<ApiResponse<List<FeeHeadDto>>> getFeeHeads(@RequestParam(required = false) Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getFeeHeads(effectiveCollegeId)));
    }

    @PostMapping("/heads")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Create Fee Head", description = "Create a new fee category (e.g. Tuition, Lab).")
    public ResponseEntity<ApiResponse<FeeHeadDto>> createFeeHead(
            @RequestParam(required = false) Long collegeId,
            @Valid @RequestBody FeeHeadDto request
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(feeService.createFeeHead(effectiveCollegeId, request), "Fee head created"));
    }

    @GetMapping("/structures")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Fee Structures", description = "Retrieve fee structures by college and/or program.")
    public ResponseEntity<ApiResponse<List<FeeStructureDto>>> getFeeStructures(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long programId
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getFeeStructures(effectiveCollegeId, programId)));
    }

    @GetMapping("/structures/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Fee Structure by ID", description = "Retrieve fee structure details with breakdown.")
    public ResponseEntity<ApiResponse<FeeStructureDto>> getFeeStructureById(@PathVariable Long id) {
        FeeStructureDto structure = feeService.getFeeStructureById(id);
        isolationService.validateCurrentUserAccessToCollege(structure.getCollegeId());
        return ResponseEntity.ok(ApiResponse.ok(structure));
    }

    @PostMapping("/structures")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Create Fee Structure", description = "Define semester-wise fee structure with breakdown.")
    public ResponseEntity<ApiResponse<FeeStructureDto>> createFeeStructure(@Valid @RequestBody CreateFeeStructureRequest request) {
        request.setCollegeId(isolationService.resolveEffectiveCollegeId(request.getCollegeId()));
        FeeStructureDto created = feeService.createFeeStructure(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Fee structure created successfully"));
    }

    @PostMapping("/structures/{id}/assign-cohort")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Assign Fee Structure to Cohort", description = "Generate student dues for all students in the program and semester.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> assignFeeStructureToCohort(
            @PathVariable Long id,
            @RequestParam Long programId,
            @RequestParam Long academicYearId,
            @RequestParam Integer semesterNumber
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(null);
        isolationService.validateCurrentUserAccessToCollege(effectiveCollegeId);
        int assigned = feeService.assignFeeStructureToCohort(id, programId, academicYearId, semesterNumber);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("assignedStudentsCount", assigned), "Fee structure assigned to cohort"));
    }

    @GetMapping("/dues")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Student Fee Dues Ledger", description = "Retrieve paginated student dues ledger with status filter.")
    public ResponseEntity<ApiResponse<PagedResponse<StudentFeeDueDto>>> getStudentFeeDues(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getStudentFeeDues(effectiveCollegeId, status, page, size)));
    }

    @GetMapping("/dues/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Student Fee Dues", description = "Retrieve all dues records for a specific student.")
    public ResponseEntity<ApiResponse<List<StudentFeeDueDto>>> getDuesByStudentId(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getDuesByStudentId(studentId)));
    }

    @PutMapping("/dues/{dueId}/adjustments")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Apply Fee Adjustment", description = "Apply discount, scholarship, or late fee adjustments to a student due.")
    public ResponseEntity<ApiResponse<StudentFeeDueDto>> applyDueAdjustment(
            @PathVariable Long dueId,
            @Valid @RequestBody ApplyDueAdjustmentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.applyDueAdjustment(dueId, request), "Due adjustments applied"));
    }

    @PostMapping("/dues/{dueId}/installments")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Create Installment Plan", description = "Split remaining student fee due into monthly installments.")
    public ResponseEntity<ApiResponse<List<FeeInstallmentDto>>> createInstallmentPlan(
            @PathVariable Long dueId,
            @Valid @RequestBody CreateInstallmentPlanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(feeService.createInstallmentPlan(dueId, request.getInstallmentCount()), "Installment plan created"));
    }

    @GetMapping("/dues/{dueId}/installments")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Due Installments", description = "List scheduled installments for a student fee due.")
    public ResponseEntity<ApiResponse<List<FeeInstallmentDto>>> getInstallmentsByDue(@PathVariable Long dueId) {
        if (isCurrentUserStudent()) {
            assertStudentOwnsDue(dueId);
        }
        return ResponseEntity.ok(ApiResponse.ok(feeService.getInstallmentsByDue(dueId)));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Collect Fee Payment", description = "Record payment, generate receipt number, and update dues ledger.")
    public ResponseEntity<ApiResponse<FeePaymentDto>> collectPayment(@Valid @RequestBody CollectFeePaymentRequest request) {
        if (isCurrentUserStudent()) {
            assertStudentOwnsDue(request.getStudentFeeDueId());
        }
        FeePaymentDto payment = feeService.collectPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(payment, "Fee payment collected successfully"));
    }

    @GetMapping("/payments")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Recent College Payments", description = "Retrieve recent fee payments for a college.")
    public ResponseEntity<ApiResponse<List<FeePaymentDto>>> getPaymentsByCollege(@RequestParam(required = false) Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getPaymentsByCollege(effectiveCollegeId)));
    }

    @GetMapping("/payments/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Student Payments", description = "Retrieve payment history for a student.")
    public ResponseEntity<ApiResponse<List<FeePaymentDto>>> getPaymentsByStudent(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getPaymentsByStudent(studentId)));
    }

    @PostMapping("/payments/{paymentPublicId}/verify")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Verify or Reject Payment", description = "Verify or reject a student-submitted online fee payment.")
    public ResponseEntity<ApiResponse<FeePaymentDto>> verifyPayment(
            @PathVariable UUID paymentPublicId,
            @Valid @RequestBody VerifyPaymentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.verifyPayment(paymentPublicId, request), "Payment verification updated"));
    }

    @PostMapping("/payments/{paymentPublicId}/refund")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Refund Payment", description = "Process full or partial refund for a verified payment and reopen dues balance.")
    public ResponseEntity<ApiResponse<FeePaymentDto>> refundPayment(
            @PathVariable UUID paymentPublicId,
            @Valid @RequestBody RefundPaymentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.refundPayment(paymentPublicId, request), "Payment refund processed"));
    }

    @GetMapping("/receipts/{receiptNumber}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Fee Receipt", description = "Retrieve detailed printable receipt data by receipt number.")
    public ResponseEntity<ApiResponse<FeeReceiptDto>> getReceipt(@PathVariable String receiptNumber) {
        assertStudentOwnsReceiptIfStudent(receiptNumber);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getReceiptByReceiptNumber(receiptNumber)));
    }

    @GetMapping(value = "/receipts/{receiptNumber}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Download Fee Receipt PDF", description = "Generate and stream official A4 PDF fee payment receipt.")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable String receiptNumber) {
        assertStudentOwnsReceiptIfStudent(receiptNumber);
        FeeReceiptDto receipt = feeService.getReceiptByReceiptNumber(receiptNumber);
        byte[] pdfBytes = feeReceiptPdfService.generateReceiptPdf(receipt);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("fee-receipt-" + receiptNumber + ".pdf")
                .build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FEE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Fee Revenue Statistics", description = "Aggregate metrics for collections, pending dues, and overdue counts.")
    public ResponseEntity<ApiResponse<FeeStatsDto>> getFeeStats(@RequestParam(required = false) Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(feeService.getFeeStats(effectiveCollegeId)));
    }

    private void assertStudentOwnsReceiptIfStudent(String receiptNumber) {
        if (isCurrentUserStudent()) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            Object principal = authentication == null ? null : authentication.getPrincipal();
            if (!(principal instanceof CustomUserDetails userDetails)
                    || !feePaymentRepository.existsByReceiptNumberAndStudent_User_IdAndIsDeletedFalse(receiptNumber, userDetails.getId())) {
                throw new AccessDeniedException("Students may only access their own receipts");
            }
        }
    }

    private void assertStudentOwnsDue(Long dueId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails userDetails)
                || !studentFeeDueRepository.existsByIdAndStudent_User_Id(dueId, userDetails.getId())) {
            throw new AccessDeniedException("Students may only pay their own fees");
        }
    }

    private boolean isCurrentUserStudent() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()));
    }
}
