package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.dto.BranchDto;
import in.college.erp.modules.academic.dto.BranchRequest;
import in.college.erp.modules.academic.service.BranchService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
@Tag(name = "Academic - Program Branches", description = "Endpoints for academic branches and specializations.")
@SecurityRequirement(name = "BearerAuth")
public class BranchController {

    private final BranchService branchService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List branches for program", description = "Retrieve list of active branches for a degree program.")
    public ResponseEntity<ApiResponse<List<BranchDto>>> getBranches(
            @RequestParam Long programId
    ) {
        List<BranchDto> list = branchService.getBranchesByProgram(programId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get branch by UUID", description = "Retrieve branch details by public UUID.")
    public ResponseEntity<ApiResponse<BranchDto>> getBranch(@PathVariable UUID publicId) {
        BranchDto dto = branchService.getBranchByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create branch", description = "Add a specialization branch under a program.")
    public ResponseEntity<ApiResponse<BranchDto>> createBranch(@Valid @RequestBody BranchRequest request) {
        BranchDto created = branchService.createBranch(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Branch created successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete branch", description = "Soft delete a program branch.")
    public ResponseEntity<ApiResponse<Void>> deleteBranch(@PathVariable UUID publicId) {
        branchService.deleteBranch(publicId);
        return ResponseEntity.ok(ApiResponse.message("Branch deleted successfully"));
    }
}
