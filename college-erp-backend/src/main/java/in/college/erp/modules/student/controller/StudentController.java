package in.college.erp.modules.student.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.student.dto.StudentDocumentDto;
import in.college.erp.modules.student.dto.StudentDto;
import in.college.erp.modules.student.dto.StudentRequest;
import in.college.erp.modules.student.service.StudentService;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.student.repository.StudentRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
@Tag(name = "Student Lifecycle & Directory", description = "Endpoints for managing student profiles, enrollments, and documents.")
@SecurityRequirement(name = "BearerAuth")
public class StudentController {

    private final StudentService studentService;
    private final StudentRepository studentRepository;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "List and search students", description = "Retrieve paginated student directory with multi-field search and filters.")
    public ResponseEntity<ApiResponse<PagedResponse<StudentDto>>> getStudents(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "firstName") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<StudentDto> paged = studentService.getStudents(
                collegeId, programId, sectionId, semester, status, search, page, size, sortBy, sortDirection
        );
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student by UUID", description = "Retrieve comprehensive student profile by public UUID.")
    public ResponseEntity<ApiResponse<StudentDto>> getStudentByPublicId(@PathVariable UUID publicId) {
        assertStudentOwnsProfile(publicId, null);
        StudentDto dto = studentService.getStudentByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/enrolment/{enrolmentNo}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student by Enrolment Number", description = "Lookup student profile by unique university enrolment number.")
    public ResponseEntity<ApiResponse<StudentDto>> getStudentByEnrolmentNo(@PathVariable String enrolmentNo) {
        assertStudentOwnsProfile(null, enrolmentNo);
        StudentDto dto = studentService.getStudentByEnrolmentNo(enrolmentNo);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Register new student", description = "Enroll a new student with automated enrolment ID generation.")
    public ResponseEntity<ApiResponse<StudentDto>> createStudent(@Valid @RequestBody StudentRequest request) {
        StudentDto created = studentService.createStudent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Student enrolled successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Update student profile", description = "Update student demographics, contact, and enrollment info.")
    public ResponseEntity<ApiResponse<StudentDto>> updateStudent(
            @PathVariable UUID publicId,
            @Valid @RequestBody StudentRequest request
    ) {
        StudentDto updated = studentService.updateStudent(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Student updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Soft delete student", description = "Mark student profile as deleted.")
    public ResponseEntity<ApiResponse<Void>> deleteStudent(@PathVariable UUID publicId) {
        studentService.deleteStudent(publicId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Student deleted successfully"));
    }

    @PostMapping(value = "/{publicId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Upload student photo", description = "Upload and store student profile photo into object storage.")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadPhoto(
            @PathVariable UUID publicId,
            @RequestPart("file") MultipartFile file
    ) {
        assertStudentOwnsProfile(publicId, null);
        String photoUrl = studentService.uploadStudentPhoto(publicId, file);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("photoUrl", photoUrl), "Photo uploaded successfully"));
    }

    @PostMapping(value = "/{publicId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Upload student document", description = "Upload student admission or verification document.")
    public ResponseEntity<ApiResponse<StudentDocumentDto>> uploadDocument(
            @PathVariable UUID publicId,
            @RequestParam("documentType") String documentType,
            @RequestPart("file") MultipartFile file
    ) {
        assertStudentOwnsProfile(publicId, null);
        StudentDocumentDto doc = studentService.uploadDocument(publicId, documentType, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(doc, "Document uploaded successfully"));
    }

    @GetMapping("/{publicId}/documents")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('STUDENT_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student documents", description = "Retrieve list of all uploaded documents for a student.")
    public ResponseEntity<ApiResponse<List<StudentDocumentDto>>> getDocuments(@PathVariable UUID publicId) {
        assertStudentOwnsProfile(publicId, null);
        List<StudentDocumentDto> docs = studentService.getStudentDocuments(publicId);
        return ResponseEntity.ok(ApiResponse.ok(docs));
    }

    private void assertStudentOwnsProfile(UUID publicId, String enrolmentNo) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new AccessDeniedException("Unable to verify student identity");
        }
        // Check RAW roles (NOT getAuthorities()) so RoleHierarchy does not misclassify higher roles as students
        if (!userDetails.getRoleNames().contains("ROLE_STUDENT")) {
            return;
        }
        boolean ownsProfile = publicId != null
                ? studentRepository.findByUserIdAndPublicId(userDetails.getId(), publicId).isPresent()
                : studentRepository.findByUserIdAndEnrolmentNoAndIsDeletedFalse(userDetails.getId(), enrolmentNo).isPresent();
        if (!ownsProfile) throw new AccessDeniedException("Students may only access their own profile");
    }
}
