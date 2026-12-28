package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.dto.StudyMaterialDto;
import in.college.erp.modules.academic.dto.StudyMaterialRequest;
import in.college.erp.modules.academic.dto.SyllabusUnitDto;
import in.college.erp.modules.academic.dto.SyllabusUnitRequest;
import in.college.erp.modules.academic.service.SyllabusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/syllabus")
@RequiredArgsConstructor
@Tag(name = "Academic - Syllabus & Study Materials", description = "Endpoints for course syllabus units, chapters, and study materials.")
@SecurityRequirement(name = "BearerAuth")
public class SyllabusController {

    private final SyllabusService syllabusService;

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.view') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get syllabus for course", description = "Retrieve syllabus units and study materials.")
    public ResponseEntity<ApiResponse<List<SyllabusUnitDto>>> getSyllabusByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(syllabusService.getSyllabusByCourse(courseId)));
    }

    @PostMapping("/units")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.create') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Add syllabus unit", description = "Add a new curriculum unit/chapter to a course.")
    public ResponseEntity<ApiResponse<SyllabusUnitDto>> createSyllabusUnit(@Valid @RequestBody SyllabusUnitRequest request) {
        SyllabusUnitDto created = syllabusService.createSyllabusUnit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Syllabus unit created successfully"));
    }

    @PutMapping("/units/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.update') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Update syllabus unit", description = "Modify syllabus unit parameters.")
    public ResponseEntity<ApiResponse<SyllabusUnitDto>> updateSyllabusUnit(
            @PathVariable UUID publicId,
            @Valid @RequestBody SyllabusUnitRequest request
    ) {
        SyllabusUnitDto updated = syllabusService.updateSyllabusUnit(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Syllabus unit updated successfully"));
    }

    @DeleteMapping("/units/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.update') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Delete syllabus unit", description = "Soft delete a syllabus unit.")
    public ResponseEntity<ApiResponse<Void>> deleteSyllabusUnit(@PathVariable UUID publicId) {
        syllabusService.deleteSyllabusUnit(publicId);
        return ResponseEntity.ok(ApiResponse.message("Syllabus unit deleted successfully"));
    }

    @PostMapping(value = {"/materials", "/units/{unitId}/materials"})
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.update') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Upload study material", description = "Attach learning resources or notes to a syllabus unit.")
    public ResponseEntity<ApiResponse<StudyMaterialDto>> addStudyMaterial(
            @PathVariable(required = false) String unitId,
            @Valid @RequestBody StudyMaterialRequest request
    ) {
        StudyMaterialDto created = syllabusService.addStudyMaterial(unitId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Study material attached successfully"));
    }

    @DeleteMapping("/materials/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('syllabus.update') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Delete study material", description = "Soft delete a study material resource.")
    public ResponseEntity<ApiResponse<Void>> deleteStudyMaterial(@PathVariable UUID publicId) {
        syllabusService.deleteStudyMaterial(publicId);
        return ResponseEntity.ok(ApiResponse.message("Study material deleted successfully"));
    }
}
