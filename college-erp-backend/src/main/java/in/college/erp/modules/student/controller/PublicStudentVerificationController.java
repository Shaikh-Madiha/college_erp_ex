package in.college.erp.modules.student.controller;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.student.dto.StudentQrVerificationDto;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public/students")
@RequiredArgsConstructor
@Tag(name = "Public ID Card Verification", description = "Read-only non-sensitive QR verification endpoint for student identity cards.")
public class PublicStudentVerificationController {

    private final StudentRepository studentRepository;

    @GetMapping("/verify/{publicId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Verify student QR ID card", description = "Returns non-sensitive identity badge fields for QR code verification.")
    public ResponseEntity<ApiResponse<StudentQrVerificationDto>> verifyStudent(@PathVariable UUID publicId) {
        Student student = studentRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Student ID card not found or inactive"));

        String first = student.getFirstName() != null ? student.getFirstName().trim() : "";
        String last = student.getLastName() != null ? student.getLastName().trim() : "";
        String fullName = (first + (last.isEmpty() ? "" : " " + last)).trim();
        String initials = ((first.isEmpty() ? "S" : first.substring(0, 1))
                + (last.isEmpty() ? "" : last.substring(0, 1))).toUpperCase();

        String deptName = null;
        if (student.getProgram() != null && student.getProgram().getDepartment() != null) {
            deptName = student.getProgram().getDepartment().getName();
        }

        StudentQrVerificationDto dto = StudentQrVerificationDto.builder()
                .verified("ACTIVE".equalsIgnoreCase(student.getStatus()) || student.getStatus() == null)
                .publicId(student.getPublicId())
                .fullName(fullName.isEmpty() ? "Student" : fullName)
                .initials(initials)
                .enrolmentNo(student.getEnrolmentNo())
                .rollNumber(student.getRollNumber())
                .collegeName(student.getCollege() != null ? student.getCollege().getName() : null)
                .collegeCode(student.getCollege() != null ? student.getCollege().getCode() : null)
                .departmentName(deptName)
                .programName(student.getProgram() != null ? student.getProgram().getName() : null)
                .programCode(student.getProgram() != null ? student.getProgram().getCode() : null)
                .currentSemester(student.getCurrentSemester())
                .sectionName(student.getSection() != null ? student.getSection().getName() : null)
                .academicYear(student.getAcademicYear() != null ? student.getAcademicYear().getYearName() : null)
                .admissionYear(student.getAdmissionDate() != null ? student.getAdmissionDate().getYear() : null)
                .status(student.getStatus() != null ? student.getStatus() : "ACTIVE")
                .build();

        return ResponseEntity.ok(ApiResponse.ok(dto, "Student ID verified"));
    }
}
