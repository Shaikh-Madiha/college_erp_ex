package in.college.erp.modules.fees.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.fees.dto.ApplyDueAdjustmentRequest;
import in.college.erp.modules.fees.dto.CollectFeePaymentRequest;
import in.college.erp.modules.fees.dto.CreateFeeStructureRequest;
import in.college.erp.modules.fees.dto.FeeHeadDto;
import in.college.erp.modules.fees.dto.FeeInstallmentDto;
import in.college.erp.modules.fees.dto.FeeItemRequest;
import in.college.erp.modules.fees.dto.FeePaymentDto;
import in.college.erp.modules.fees.dto.FeeReceiptDto;
import in.college.erp.modules.fees.dto.FeeStatsDto;
import in.college.erp.modules.fees.dto.FeeStructureDto;
import in.college.erp.modules.fees.dto.FeeStructureItemDto;
import in.college.erp.modules.fees.dto.RefundPaymentRequest;
import in.college.erp.modules.fees.dto.StudentFeeDueDto;
import in.college.erp.modules.fees.dto.VerifyPaymentRequest;
import in.college.erp.modules.fees.entity.FeeHead;
import in.college.erp.modules.fees.entity.FeeInstallment;
import in.college.erp.modules.fees.entity.FeePayment;
import in.college.erp.modules.fees.entity.FeeStructure;
import in.college.erp.modules.fees.entity.FeeStructureItem;
import in.college.erp.modules.fees.entity.StudentFeeDue;
import in.college.erp.modules.fees.repository.FeeHeadRepository;
import in.college.erp.modules.fees.repository.FeeInstallmentRepository;
import in.college.erp.modules.fees.repository.FeePaymentRepository;
import in.college.erp.modules.fees.repository.FeeStructureItemRepository;
import in.college.erp.modules.fees.repository.FeeStructureRepository;
import in.college.erp.modules.fees.repository.StudentFeeDueRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeeServiceImpl implements FeeService {

    private final FeeHeadRepository feeHeadRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final FeeStructureItemRepository feeStructureItemRepository;
    private final StudentFeeDueRepository studentFeeDueRepository;
    private final FeePaymentRepository feePaymentRepository;
    private final FeeInstallmentRepository feeInstallmentRepository;
    private final CollegeRepository collegeRepository;
    private final ProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<FeeHeadDto> getFeeHeads(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        return feeHeadRepository.findByCollegeIdAndIsDeletedFalse(collegeId).stream()
                .map(this::toFeeHeadDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FeeHeadDto createFeeHead(Long collegeId, FeeHeadDto request) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        College college = collegeRepository.findByIdAndIsDeletedFalse(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", collegeId));

        FeeHead head = FeeHead.builder()
                .college(college)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .description(request.getDescription())
                .build();

        head = feeHeadRepository.save(head);
        return toFeeHeadDto(head);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeStructureDto> getFeeStructures(Long collegeId, Long programId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        List<FeeStructure> structures;
        if (programId != null) {
            structures = feeStructureRepository.findByProgramIdAndIsDeletedFalse(programId).stream()
                    .filter(structure -> structure.getCollege().getId().equals(collegeId))
                    .toList();
        } else if (collegeId != null) {
            structures = feeStructureRepository.findByCollegeIdAndIsDeletedFalse(collegeId);
        } else {
            structures = feeStructureRepository.findAll();
        }
        return structures.stream()
                .filter(s -> !s.isDeleted())
                .map(this::toFeeStructureDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public FeeStructureDto getFeeStructureById(Long id) {
        FeeStructure structure = feeStructureRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("FeeStructure", "id", id));
        isolationService.validateCurrentUserAccessToCollege(structure.getCollege().getId());
        return toFeeStructureDto(structure);
    }

    @Override
    @Transactional
    public FeeStructureDto createFeeStructure(CreateFeeStructureRequest request) {
        College college = collegeRepository.findByIdAndIsDeletedFalse(request.getCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));
        Program program = programRepository.findByIdAndIsDeletedFalse(request.getProgramId())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", request.getProgramId()));
        isolationService.validateCurrentUserAccessToCollege(college.getId());
        if (!program.getDepartment().getCollege().getId().equals(college.getId())) {
            throw new IllegalArgumentException("Program does not belong to the selected institution");
        }
        AcademicYear academicYear = academicYearRepository.findByIdAndIsDeletedFalse(request.getAcademicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", request.getAcademicYearId()));
        if (academicYear.getCollege() != null && !academicYear.getCollege().getId().equals(college.getId())) {
            throw new IllegalArgumentException("Academic year does not belong to the selected institution");
        }
        isolationService.validateCurrentUserAccessToCollege(college.getId());

        BigDecimal total = BigDecimal.ZERO;
        List<FeeStructureItem> items = new ArrayList<>();

        FeeStructure structure = FeeStructure.builder()
                .college(college)
                .program(program)
                .academicYear(academicYear)
                .semesterNumber(request.getSemesterNumber())
                .name(request.getName())
                .dueDate(request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusMonths(1))
                .totalAmount(BigDecimal.ZERO)
                .build();

        for (FeeItemRequest itemReq : request.getItems()) {
            FeeHead head = feeHeadRepository.findById(itemReq.getFeeHeadId())
                    .filter(candidate -> !candidate.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("FeeHead", "id", itemReq.getFeeHeadId()));
            if (!head.getCollege().getId().equals(college.getId())) {
                throw new IllegalArgumentException("Fee head does not belong to the selected institution");
            }
            FeeStructureItem item = FeeStructureItem.builder()
                    .feeStructure(structure)
                    .feeHead(head)
                    .amount(itemReq.getAmount())
                    .build();
            items.add(item);
            total = total.add(itemReq.getAmount());
        }

        structure.setTotalAmount(total);
        structure.setItems(items);

        FeeStructure saved = feeStructureRepository.save(structure);
        log.info("Created fee structure: {} with total {}", saved.getName(), saved.getTotalAmount());
        return toFeeStructureDto(saved);
    }

    @Override
    @Transactional
    public int assignFeeStructureToCohort(Long feeStructureId, Long programId, Long academicYearId, Integer semesterNumber) {
        FeeStructure structure = feeStructureRepository.findById(feeStructureId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("FeeStructure", "id", feeStructureId));
        isolationService.validateCurrentUserAccessToCollege(structure.getCollege().getId());
        if (!structure.getProgram().getId().equals(programId)
                || !structure.getAcademicYear().getId().equals(academicYearId)
                || !structure.getSemesterNumber().equals(semesterNumber)) {
            throw new IllegalArgumentException("Cohort does not match the fee structure");
        }

        List<Student> students = studentRepository.findByProgramIdAndCurrentSemesterAndIsDeletedFalse(programId, semesterNumber);
        int assignedCount = 0;

        for (Student student : students) {
            boolean exists = studentFeeDueRepository
                    .findByStudentIdAndFeeStructureIdAndIsDeletedFalse(student.getId(), structure.getId())
                    .isPresent();

            if (!exists) {
                StudentFeeDue due = StudentFeeDue.builder()
                        .student(student)
                        .feeStructure(structure)
                        .academicYear(structure.getAcademicYear())
                        .semesterNumber(semesterNumber)
                        .totalAmount(structure.getTotalAmount())
                        .paidAmount(BigDecimal.ZERO)
                        .dueAmount(structure.getTotalAmount())
                        .status("PENDING")
                        .dueDate(structure.getDueDate())
                        .build();
                studentFeeDueRepository.save(due);
                assignedCount++;
            }
        }
        log.info("Assigned fee structure ID {} to {} students", feeStructureId, assignedCount);
        return assignedCount;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StudentFeeDueDto> getStudentFeeDues(Long collegeId, String status, int page, int size) {
        if (collegeId != null) {
            isolationService.validateCurrentUserAccessToCollege(collegeId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<StudentFeeDue> duesPage = studentFeeDueRepository.findAllWithFilters(collegeId, status, pageable);

        return PagedResponse.of(duesPage, this::toStudentFeeDueDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentFeeDueDto> getDuesByStudentId(Long studentId) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        if (student.getCollege() == null) {
            throw new ResourceNotFoundException("Student institution", "studentId", studentId);
        }
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        return studentFeeDueRepository.findByStudentIdAndIsDeletedFalse(studentId).stream()
                .map(this::toStudentFeeDueDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StudentFeeDueDto applyDueAdjustment(Long dueId, ApplyDueAdjustmentRequest request) {
        StudentFeeDue due = studentFeeDueRepository.findByIdForUpdate(dueId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", dueId));
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());

        if (request.getDiscountAmount() != null) {
            due.setDiscountAmount(request.getDiscountAmount());
        }
        if (request.getScholarshipAmount() != null) {
            due.setScholarshipAmount(request.getScholarshipAmount());
        }
        if (request.getLateFeeAmount() != null) {
            due.setLateFeeAmount(request.getLateFeeAmount());
        }
        if (StringUtils.hasText(request.getReason())) {
            due.setDiscountReason(request.getReason().trim());
        }

        recalculateDueBalance(due);
        return toStudentFeeDueDto(studentFeeDueRepository.save(due));
    }

    @Override
    @Transactional
    public List<FeeInstallmentDto> createInstallmentPlan(Long dueId, int installmentCount) {
        StudentFeeDue due = studentFeeDueRepository.findByIdForUpdate(dueId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", dueId));
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());

        if (due.getDueAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Cannot create installments for a fully paid due");
        }

        List<FeeInstallment> existing = feeInstallmentRepository
                .findByStudentFeeDueIdAndIsDeletedFalseOrderByInstallmentNumberAsc(dueId);
        if (!existing.isEmpty()) {
            throw new IllegalArgumentException("An installment plan already exists for this due");
        }

        BigDecimal remaining = due.getDueAmount();
        BigDecimal perInstallment = remaining.divide(BigDecimal.valueOf(installmentCount), 2, RoundingMode.DOWN);
        BigDecimal allocated = BigDecimal.ZERO;
        LocalDate baseDate = due.getDueDate() != null ? due.getDueDate() : LocalDate.now();

        List<FeeInstallment> created = new ArrayList<>();
        for (int i = 1; i <= installmentCount; i++) {
            BigDecimal instAmount = (i == installmentCount) ? remaining.subtract(allocated) : perInstallment;
            allocated = allocated.add(instAmount);
            FeeInstallment inst = FeeInstallment.builder()
                    .studentFeeDue(due)
                    .installmentNumber(i)
                    .amount(instAmount)
                    .paidAmount(BigDecimal.ZERO)
                    .dueDate(baseDate.plusMonths(i - 1L))
                    .status("PENDING")
                    .build();
            inst.setTenantId(due.getTenantId());
            created.add(feeInstallmentRepository.save(inst));
        }

        due.setInstallmentPlan(installmentCount + "_INSTALLMENTS");
        studentFeeDueRepository.save(due);

        return created.stream().map(this::toInstallmentDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeInstallmentDto> getInstallmentsByDue(Long dueId) {
        StudentFeeDue due = studentFeeDueRepository.findById(dueId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", dueId));
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());
        return feeInstallmentRepository.findByStudentFeeDueIdAndIsDeletedFalseOrderByInstallmentNumberAsc(dueId)
                .stream()
                .map(this::toInstallmentDto)
                .toList();
    }

    @Override
    @Transactional
    public FeePaymentDto collectPayment(CollectFeePaymentRequest request) {
        String paymentMode = request.getPaymentMode() == null ? "" : request.getPaymentMode().trim().toUpperCase(Locale.ROOT);
        boolean isStudent = isCurrentUserStudent();

        if (isStudent) {
            if (!List.of("UPI", "ONLINE", "NET_BANKING", "CARD", "BANK_TRANSFER").contains(paymentMode)) {
                throw new IllegalArgumentException("Students may pay using UPI, ONLINE, CARD, NET_BANKING, or BANK_TRANSFER");
            }
        } else if (!List.of("CASH", "UPI", "BANK_TRANSFER", "DEMAND_DRAFT", "ONLINE", "CARD", "NET_BANKING").contains(paymentMode)) {
            throw new IllegalArgumentException("Unsupported payment mode: " + paymentMode);
        }

        if (!"CASH".equals(paymentMode) && (request.getTransactionReference() == null
                || request.getTransactionReference().isBlank())) {
            throw new IllegalArgumentException("A transaction reference is required for non-cash payments");
        }

        // Idempotency check
        if (StringUtils.hasText(request.getIdempotencyKey())) {
            var existingIdempotent = feePaymentRepository
                    .findByStudentFeeDueIdAndIdempotencyKeyAndIsDeletedFalse(
                            request.getStudentFeeDueId(), request.getIdempotencyKey().trim());
            if (existingIdempotent.isPresent()) {
                return toFeePaymentDto(existingIdempotent.get());
            }
        }

        // Duplicate transaction reference prevention
        if (StringUtils.hasText(request.getTransactionReference())
                && feePaymentRepository.existsByTransactionReferenceAndStatusAndIsDeletedFalse(
                        request.getTransactionReference().trim(), "SUCCESS")) {
            throw new IllegalArgumentException("Duplicate payment detected: transaction reference already recorded");
        }

        StudentFeeDue due = studentFeeDueRepository.findByIdForUpdate(request.getStudentFeeDueId())
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", request.getStudentFeeDueId()));
        if (due.getStudent().getCollege() == null) {
            throw new ResourceNotFoundException("Student institution", "studentId", due.getStudent().getId());
        }
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());

        if (due.getDueAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Fee is already fully paid for this due record.");
        }

        BigDecimal paymentAmount = request.getAmountPaid();
        if (paymentAmount.compareTo(due.getDueAmount()) > 0) {
            throw new IllegalArgumentException(
                    String.format("Payment amount (₹%s) exceeds current remaining due (₹%s)", paymentAmount, due.getDueAmount())
            );
        }

        String receiptNumber = "REC-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String verifiedStatus = isStudent ? "PENDING_VERIFICATION" : "VERIFIED";

        FeePayment payment = FeePayment.builder()
                .studentFeeDue(due)
                .student(due.getStudent())
                .receiptNumber(receiptNumber)
                .amountPaid(paymentAmount)
                .paymentDate(Instant.now())
                .paymentMode(paymentMode)
                .transactionReference(StringUtils.hasText(request.getTransactionReference()) ? request.getTransactionReference().trim() : null)
                .status("SUCCESS")
                .verifiedStatus(verifiedStatus)
                .refundAmount(BigDecimal.ZERO)
                .idempotencyKey(StringUtils.hasText(request.getIdempotencyKey()) ? request.getIdempotencyKey().trim() : null)
                .installmentNumber(request.getInstallmentNumber())
                .remarks(request.getRemarks())
                .build();

        payment = feePaymentRepository.save(payment);

        // Update student dues ledger and installment progress
        due.setPaidAmount(due.getPaidAmount().add(paymentAmount));
        recalculateDueBalance(due);
        studentFeeDueRepository.save(due);

        applyPaymentToInstallments(due.getId(), paymentAmount);

        log.info("Recorded fee payment {} for student {}: ₹{}",
                receiptNumber, due.getStudent().getEnrolmentNo(), paymentAmount);

        return toFeePaymentDto(payment);
    }

    @Override
    @Transactional
    public FeePaymentDto verifyPayment(UUID paymentPublicId, VerifyPaymentRequest request) {
        FeePayment payment = feePaymentRepository.findByPublicIdAndIsDeletedFalse(paymentPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("FeePayment", "publicId", paymentPublicId));
        StudentFeeDue due = studentFeeDueRepository.findByIdForUpdate(payment.getStudentFeeDue().getId())
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", payment.getStudentFeeDue().getId()));
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());

        String targetStatus = request.getVerifiedStatus().trim().toUpperCase(Locale.ROOT);
        if (!List.of("VERIFIED", "REJECTED").contains(targetStatus)) {
            throw new IllegalArgumentException("Verification status must be VERIFIED or REJECTED");
        }

        if ("REJECTED".equals(targetStatus) && "SUCCESS".equals(payment.getStatus())) {
            payment.setStatus("CANCELLED");
            payment.setVerifiedStatus("REJECTED");
            due.setPaidAmount(due.getPaidAmount().subtract(payment.getAmountPaid()).max(BigDecimal.ZERO));
            recalculateDueBalance(due);
            studentFeeDueRepository.save(due);
            syncInstallmentsWithPaidAmount(due.getId(), due.getPaidAmount());
        } else {
            payment.setVerifiedStatus(targetStatus);
        }

        if (StringUtils.hasText(request.getRemarks())) {
            payment.setRemarks(request.getRemarks().trim());
        }
        return toFeePaymentDto(feePaymentRepository.save(payment));
    }

    @Override
    @Transactional
    public FeePaymentDto refundPayment(UUID paymentPublicId, RefundPaymentRequest request) {
        FeePayment payment = feePaymentRepository.findByPublicIdAndIsDeletedFalse(paymentPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("FeePayment", "publicId", paymentPublicId));
        StudentFeeDue due = studentFeeDueRepository.findByIdForUpdate(payment.getStudentFeeDue().getId())
                .orElseThrow(() -> new ResourceNotFoundException("StudentFeeDue", "id", payment.getStudentFeeDue().getId()));
        isolationService.validateCurrentUserAccessToCollege(due.getStudent().getCollege().getId());

        if (!"SUCCESS".equals(payment.getStatus())) {
            throw new IllegalArgumentException("Only successful payments can be refunded");
        }

        BigDecimal alreadyRefunded = payment.getRefundAmount() != null ? payment.getRefundAmount() : BigDecimal.ZERO;
        BigDecimal maxRefundable = payment.getAmountPaid().subtract(alreadyRefunded);
        if (request.getRefundAmount().compareTo(maxRefundable) > 0) {
            throw new IllegalArgumentException("Refund amount exceeds remaining refundable payment amount");
        }

        BigDecimal newRefundTotal = alreadyRefunded.add(request.getRefundAmount());
        payment.setRefundAmount(newRefundTotal);
        payment.setRefundReason(request.getReason().trim());
        payment.setRefundedAt(Instant.now());
        if (newRefundTotal.compareTo(payment.getAmountPaid()) >= 0) {
            payment.setStatus("REFUNDED");
        }

        due.setPaidAmount(due.getPaidAmount().subtract(request.getRefundAmount()).max(BigDecimal.ZERO));
        recalculateDueBalance(due);
        studentFeeDueRepository.save(due);
        syncInstallmentsWithPaidAmount(due.getId(), due.getPaidAmount());

        return toFeePaymentDto(feePaymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeePaymentDto> getPaymentsByStudent(Long studentId) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        return feePaymentRepository.findByStudentIdAndIsDeletedFalseOrderByPaymentDateDesc(studentId)
                .stream()
                .map(this::toFeePaymentDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeePaymentDto> getPaymentsByCollege(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return feePaymentRepository.findRecentByCollege(effectiveCollegeId)
                .stream()
                .map(this::toFeePaymentDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FeeReceiptDto getReceiptByReceiptNumber(String receiptNumber) {
        FeePayment payment = feePaymentRepository.findByReceiptNumberAndIsDeletedFalse(receiptNumber)
                .orElseThrow(() -> new ResourceNotFoundException("FeePayment", "receiptNumber", receiptNumber));

        StudentFeeDue due = payment.getStudentFeeDue();
        Student student = payment.getStudent();
        FeeStructure structure = due.getFeeStructure();
        College college = student.getCollege();
        if (college == null) {
            throw new ResourceNotFoundException("College", "studentId", student.getId());
        }
        isolationService.validateCurrentUserAccessToCollege(college.getId());

        List<FeeStructureItemDto> breakdown = structure.getItems().stream()
                .map(item -> FeeStructureItemDto.builder()
                        .id(item.getId())
                        .publicId(item.getPublicId())
                        .feeHeadId(item.getFeeHead().getId())
                        .feeHeadCode(item.getFeeHead().getCode())
                        .feeHeadName(item.getFeeHead().getName())
                        .amount(item.getAmount())
                        .build())
                .collect(Collectors.toList());

        return FeeReceiptDto.builder()
                .receiptNumber(payment.getReceiptNumber())
                .paymentPublicId(payment.getPublicId())
                .paymentDate(payment.getPaymentDate())
                .collegeName(college.getName())
                .collegeAddress(college.getAddress())
                .collegeEmail(college.getEmail())
                .studentName(student.getFirstName() + (student.getLastName() != null ? " " + student.getLastName() : ""))
                .enrolmentNo(student.getEnrolmentNo())
                .rollNumber(student.getRollNumber())
                .programName(student.getProgram() != null ? student.getProgram().getName() : "")
                .semesterNumber(due.getSemesterNumber())
                .feeStructureName(structure.getName())
                .breakdown(breakdown)
                .totalFeeAmount(due.getTotalAmount())
                .discountAmount(due.getDiscountAmount())
                .scholarshipAmount(due.getScholarshipAmount())
                .lateFeeAmount(due.getLateFeeAmount())
                .amountPaidThisTransaction(payment.getAmountPaid())
                .totalPaidTillDate(due.getPaidAmount())
                .remainingBalance(due.getDueAmount())
                .paymentMode(payment.getPaymentMode())
                .transactionReference(payment.getTransactionReference())
                .status(payment.getStatus())
                .verifiedStatus(payment.getVerifiedStatus())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public FeeStatsDto getFeeStats(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        BigDecimal totalPaid = studentFeeDueRepository.sumTotalPaidByCollege(collegeId);
        BigDecimal totalDue = studentFeeDueRepository.sumTotalDueByCollege(collegeId);
        long paidCount = studentFeeDueRepository.countByStatusAndCollege("PAID", collegeId);
        long pendingCount = studentFeeDueRepository.countByStatusAndCollege("PENDING", collegeId);
        long overdueCount = studentFeeDueRepository.countByStatusAndCollege("OVERDUE", collegeId);
        long transactionsCount = feePaymentRepository.countByStatusAndCollege("SUCCESS", collegeId);

        return FeeStatsDto.builder()
                .totalCollected(totalPaid != null ? totalPaid : BigDecimal.ZERO)
                .totalPending(totalDue != null ? totalDue : BigDecimal.ZERO)
                .totalPaidStudents(paidCount)
                .totalPendingStudents(pendingCount)
                .totalOverdueStudents(overdueCount)
                .totalTransactions(transactionsCount)
                .build();
    }

    private FeeHeadDto toFeeHeadDto(FeeHead head) {
        return FeeHeadDto.builder()
                .id(head.getId())
                .publicId(head.getPublicId())
                .collegeId(head.getCollege().getId())
                .code(head.getCode())
                .name(head.getName())
                .description(head.getDescription())
                .build();
    }

    private FeeStructureDto toFeeStructureDto(FeeStructure s) {
        List<FeeStructureItemDto> itemDtos = s.getItems().stream()
                .map(i -> FeeStructureItemDto.builder()
                        .id(i.getId())
                        .publicId(i.getPublicId())
                        .feeHeadId(i.getFeeHead().getId())
                        .feeHeadCode(i.getFeeHead().getCode())
                        .feeHeadName(i.getFeeHead().getName())
                        .amount(i.getAmount())
                        .build())
                .collect(Collectors.toList());

        return FeeStructureDto.builder()
                .id(s.getId())
                .publicId(s.getPublicId())
                .collegeId(s.getCollege().getId())
                .collegeName(s.getCollege().getName())
                .programId(s.getProgram().getId())
                .programCode(s.getProgram().getCode())
                .programName(s.getProgram().getName())
                .academicYearId(s.getAcademicYear().getId())
                .academicYearName(s.getAcademicYear().getYearName())
                .semesterNumber(s.getSemesterNumber())
                .name(s.getName())
                .totalAmount(s.getTotalAmount())
                .dueDate(s.getDueDate())
                .items(itemDtos)
                .build();
    }

    private StudentFeeDueDto toStudentFeeDueDto(StudentFeeDue due) {
        Student s = due.getStudent();
        String studentName = s != null ? s.getFirstName() + (s.getLastName() != null ? " " + s.getLastName() : "") : "";

        return StudentFeeDueDto.builder()
                .id(due.getId())
                .publicId(due.getPublicId())
                .studentId(s != null ? s.getId() : null)
                .studentEnrolmentNo(s != null ? s.getEnrolmentNo() : null)
                .studentName(studentName)
                .studentEmail(s != null ? s.getEmail() : null)
                .feeStructureId(due.getFeeStructure().getId())
                .feeStructureName(due.getFeeStructure().getName())
                .academicYearId(due.getAcademicYear().getId())
                .academicYearName(due.getAcademicYear().getYearName())
                .semesterNumber(due.getSemesterNumber())
                .totalAmount(due.getTotalAmount())
                .paidAmount(due.getPaidAmount())
                .dueAmount(due.getDueAmount())
                .discountAmount(due.getDiscountAmount())
                .scholarshipAmount(due.getScholarshipAmount())
                .lateFeeAmount(due.getLateFeeAmount())
                .installmentPlan(due.getInstallmentPlan())
                .discountReason(due.getDiscountReason())
                .status(due.getStatus())
                .dueDate(due.getDueDate())
                .build();
    }

    private void recalculateDueBalance(StudentFeeDue due) {
        BigDecimal discount = due.getDiscountAmount() != null ? due.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal scholarship = due.getScholarshipAmount() != null ? due.getScholarshipAmount() : BigDecimal.ZERO;
        BigDecimal lateFee = due.getLateFeeAmount() != null ? due.getLateFeeAmount() : BigDecimal.ZERO;
        BigDecimal paid = due.getPaidAmount() != null ? due.getPaidAmount() : BigDecimal.ZERO;

        BigDecimal netTotal = due.getTotalAmount().add(lateFee).subtract(discount).subtract(scholarship).max(BigDecimal.ZERO);
        BigDecimal newDue = netTotal.subtract(paid).max(BigDecimal.ZERO);
        due.setDueAmount(newDue);

        if (newDue.compareTo(BigDecimal.ZERO) <= 0) {
            due.setStatus("PAID");
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            due.setStatus("PARTIAL");
        } else {
            due.setStatus("PENDING");
        }
    }

    private void applyPaymentToInstallments(Long dueId, BigDecimal paymentAmount) {
        List<FeeInstallment> installments = feeInstallmentRepository
                .findByStudentFeeDueIdAndIsDeletedFalseOrderByInstallmentNumberAsc(dueId);
        if (installments.isEmpty()) return;

        BigDecimal remainingToApply = paymentAmount;
        for (FeeInstallment inst : installments) {
            if (remainingToApply.compareTo(BigDecimal.ZERO) <= 0) break;
            BigDecimal unpaid = inst.getAmount().subtract(inst.getPaidAmount());
            if (unpaid.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal applied = remainingToApply.min(unpaid);
            inst.setPaidAmount(inst.getPaidAmount().add(applied));
            if (inst.getPaidAmount().compareTo(inst.getAmount()) >= 0) {
                inst.setStatus("PAID");
            } else {
                inst.setStatus("PARTIAL");
            }
            feeInstallmentRepository.save(inst);
            remainingToApply = remainingToApply.subtract(applied);
        }
    }

    private void syncInstallmentsWithPaidAmount(Long dueId, BigDecimal totalPaid) {
        List<FeeInstallment> installments = feeInstallmentRepository
                .findByStudentFeeDueIdAndIsDeletedFalseOrderByInstallmentNumberAsc(dueId);
        if (installments.isEmpty()) return;

        BigDecimal remaining = totalPaid != null ? totalPaid : BigDecimal.ZERO;
        for (FeeInstallment inst : installments) {
            BigDecimal applied = remaining.min(inst.getAmount()).max(BigDecimal.ZERO);
            inst.setPaidAmount(applied);
            if (applied.compareTo(inst.getAmount()) >= 0) {
                inst.setStatus("PAID");
            } else if (applied.compareTo(BigDecimal.ZERO) > 0) {
                inst.setStatus("PARTIAL");
            } else {
                inst.setStatus("PENDING");
            }
            feeInstallmentRepository.save(inst);
            remaining = remaining.subtract(applied);
        }
    }

    private boolean isCurrentUserStudent() {
        in.college.erp.modules.auth.entity.User currentUser = isolationService.getCurrentUser();
        return currentUser != null && isolationService.isStudentOnly(currentUser);
    }

    private FeeInstallmentDto toInstallmentDto(FeeInstallment inst) {
        return FeeInstallmentDto.builder()
                .id(inst.getId())
                .publicId(inst.getPublicId())
                .studentFeeDueId(inst.getStudentFeeDue().getId())
                .installmentNumber(inst.getInstallmentNumber())
                .amount(inst.getAmount())
                .paidAmount(inst.getPaidAmount())
                .dueDate(inst.getDueDate())
                .status(inst.getStatus())
                .build();
    }

    private FeePaymentDto toFeePaymentDto(FeePayment p) {
        Student s = p.getStudent();
        String sName = s != null ? s.getFirstName() + (s.getLastName() != null ? " " + s.getLastName() : "") : "";
        return FeePaymentDto.builder()
                .id(p.getId())
                .publicId(p.getPublicId())
                .studentFeeDueId(p.getStudentFeeDue().getId())
                .studentId(s != null ? s.getId() : null)
                .studentName(sName)
                .studentEnrolmentNo(s != null ? s.getEnrolmentNo() : null)
                .receiptNumber(p.getReceiptNumber())
                .amountPaid(p.getAmountPaid())
                .paymentDate(p.getPaymentDate())
                .paymentMode(p.getPaymentMode())
                .transactionReference(p.getTransactionReference())
                .status(p.getStatus())
                .verifiedStatus(p.getVerifiedStatus())
                .refundAmount(p.getRefundAmount())
                .refundReason(p.getRefundReason())
                .refundedAt(p.getRefundedAt())
                .installmentNumber(p.getInstallmentNumber())
                .remarks(p.getRemarks())
                .build();
    }
}
