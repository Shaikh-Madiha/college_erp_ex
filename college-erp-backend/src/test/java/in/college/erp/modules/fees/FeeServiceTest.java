package in.college.erp.modules.fees;

import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.fees.dto.CollectFeePaymentRequest;
import in.college.erp.modules.fees.dto.FeeHeadDto;
import in.college.erp.modules.fees.dto.FeePaymentDto;
import in.college.erp.modules.fees.dto.FeeStatsDto;
import in.college.erp.modules.fees.entity.FeeHead;
import in.college.erp.modules.fees.entity.FeePayment;
import in.college.erp.modules.fees.entity.FeeStructure;
import in.college.erp.modules.fees.entity.StudentFeeDue;
import in.college.erp.modules.fees.repository.FeeHeadRepository;
import in.college.erp.modules.fees.repository.FeeInstallmentRepository;
import in.college.erp.modules.fees.repository.FeePaymentRepository;
import in.college.erp.modules.fees.repository.FeeStructureItemRepository;
import in.college.erp.modules.fees.repository.FeeStructureRepository;
import in.college.erp.modules.fees.repository.StudentFeeDueRepository;
import in.college.erp.modules.fees.service.FeeServiceImpl;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock
    private FeeHeadRepository feeHeadRepository;

    @Mock
    private FeeStructureRepository feeStructureRepository;

    @Mock
    private FeeStructureItemRepository feeStructureItemRepository;

    @Mock
    private StudentFeeDueRepository studentFeeDueRepository;

    @Mock
    private FeePaymentRepository feePaymentRepository;

    @Mock
    private FeeInstallmentRepository feeInstallmentRepository;

    @Mock
    private CollegeRepository collegeRepository;

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private AcademicYearRepository academicYearRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private InstitutionIsolationService isolationService;

    @InjectMocks
    private FeeServiceImpl feeService;

    @Test
    @DisplayName("Should list fee heads by college ID")
    void testGetFeeHeads() {
        College college = College.builder().code("CX-ENG").name("CodeX College").build();
        college.setId(1L);

        FeeHead head = FeeHead.builder()
                .college(college)
                .code("TUITION")
                .name("Tuition Fee")
                .description("Semester Instruction")
                .build();
        head.setId(10L);
        head.setPublicId(UUID.randomUUID());

        when(feeHeadRepository.findByCollegeIdAndIsDeletedFalse(1L)).thenReturn(List.of(head));

        List<FeeHeadDto> result = feeService.getFeeHeads(1L);
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("TUITION", result.get(0).getCode());
    }

    @Test
    @DisplayName("Should collect fee payment and update dues ledger")
    void testCollectFeePayment() {
        College college = College.builder().code("CX-ENG").name("CodeX College").build();
        college.setId(1L);

        Student student = Student.builder()
                .college(college)
                .enrolmentNo("ENR-001")
                .firstName("Aarav")
                .lastName("Sharma")
                .email("aarav@college.erp")
                .build();
        student.setId(100L);

        FeeStructure structure = FeeStructure.builder()
                .college(college)
                .name("Standard Fee")
                .totalAmount(BigDecimal.valueOf(75000.00))
                .build();
        structure.setId(50L);

        StudentFeeDue due = StudentFeeDue.builder()
                .student(student)
                .feeStructure(structure)
                .totalAmount(BigDecimal.valueOf(75000.00))
                .paidAmount(BigDecimal.ZERO)
                .dueAmount(BigDecimal.valueOf(75000.00))
                .status("PENDING")
                .build();
        due.setId(200L);

        when(studentFeeDueRepository.findByIdForUpdate(200L)).thenReturn(Optional.of(due));
        when(feePaymentRepository.save(any(FeePayment.class))).thenAnswer(invocation -> {
            FeePayment fp = invocation.getArgument(0);
            fp.setId(1001L);
            fp.setPublicId(UUID.randomUUID());
            fp.setCreatedAt(Instant.now());
            return fp;
        });

        CollectFeePaymentRequest request = CollectFeePaymentRequest.builder()
                .studentFeeDueId(200L)
                .amountPaid(BigDecimal.valueOf(40000.00))
                .paymentMode("UPI")
                .transactionReference("UPI-12345678")
                .remarks("Partial installment")
                .build();

        FeePaymentDto paymentDto = feeService.collectPayment(request);

        assertNotNull(paymentDto);
        assertEquals("SUCCESS", paymentDto.getStatus());
        assertEquals(BigDecimal.valueOf(40000.00), paymentDto.getAmountPaid());
        assertEquals("PARTIAL", due.getStatus());
        assertEquals(BigDecimal.valueOf(40000.00), due.getPaidAmount());
        assertEquals(BigDecimal.valueOf(35000.00), due.getDueAmount());
    }

    @Test
    @DisplayName("Should retrieve fee statistics")
    void testGetFeeStats() {
        when(studentFeeDueRepository.sumTotalPaidByCollege(1L)).thenReturn(BigDecimal.valueOf(14250000.00));
        when(studentFeeDueRepository.sumTotalDueByCollege(1L)).thenReturn(BigDecimal.valueOf(2850000.00));
        when(studentFeeDueRepository.countByStatusAndCollege("PAID", 1L)).thenReturn(1980L);
        when(studentFeeDueRepository.countByStatusAndCollege("PENDING", 1L)).thenReturn(120L);
        when(studentFeeDueRepository.countByStatusAndCollege("OVERDUE", 1L)).thenReturn(120L);
        when(feePaymentRepository.countByStatusAndCollege("SUCCESS", 1L)).thenReturn(2150L);

        FeeStatsDto stats = feeService.getFeeStats(1L);
        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(14250000.00), stats.getTotalCollected());
        assertEquals(1980L, stats.getTotalPaidStudents());
        assertEquals(120L, stats.getTotalOverdueStudents());
        assertEquals(2150L, stats.getTotalTransactions());
    }
}
