package in.college.erp.modules.fees.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.fees.dto.ApplyDueAdjustmentRequest;
import in.college.erp.modules.fees.dto.CollectFeePaymentRequest;
import in.college.erp.modules.fees.dto.CreateFeeStructureRequest;
import in.college.erp.modules.fees.dto.FeeHeadDto;
import in.college.erp.modules.fees.dto.FeeInstallmentDto;
import in.college.erp.modules.fees.dto.FeePaymentDto;
import in.college.erp.modules.fees.dto.FeeReceiptDto;
import in.college.erp.modules.fees.dto.FeeStatsDto;
import in.college.erp.modules.fees.dto.FeeStructureDto;
import in.college.erp.modules.fees.dto.RefundPaymentRequest;
import in.college.erp.modules.fees.dto.StudentFeeDueDto;
import in.college.erp.modules.fees.dto.VerifyPaymentRequest;

import java.util.List;
import java.util.UUID;

public interface FeeService {

    List<FeeHeadDto> getFeeHeads(Long collegeId);

    FeeHeadDto createFeeHead(Long collegeId, FeeHeadDto request);

    List<FeeStructureDto> getFeeStructures(Long collegeId, Long programId);

    FeeStructureDto getFeeStructureById(Long id);

    FeeStructureDto createFeeStructure(CreateFeeStructureRequest request);

    int assignFeeStructureToCohort(Long feeStructureId, Long programId, Long academicYearId, Integer semesterNumber);

    PagedResponse<StudentFeeDueDto> getStudentFeeDues(Long collegeId, String status, int page, int size);

    List<StudentFeeDueDto> getDuesByStudentId(Long studentId);

    StudentFeeDueDto applyDueAdjustment(Long dueId, ApplyDueAdjustmentRequest request);

    List<FeeInstallmentDto> createInstallmentPlan(Long dueId, int installmentCount);

    List<FeeInstallmentDto> getInstallmentsByDue(Long dueId);

    FeePaymentDto collectPayment(CollectFeePaymentRequest request);

    FeePaymentDto verifyPayment(UUID paymentPublicId, VerifyPaymentRequest request);

    FeePaymentDto refundPayment(UUID paymentPublicId, RefundPaymentRequest request);

    List<FeePaymentDto> getPaymentsByStudent(Long studentId);

    List<FeePaymentDto> getPaymentsByCollege(Long collegeId);

    FeeReceiptDto getReceiptByReceiptNumber(String receiptNumber);

    FeeStatsDto getFeeStats(Long collegeId);
}
