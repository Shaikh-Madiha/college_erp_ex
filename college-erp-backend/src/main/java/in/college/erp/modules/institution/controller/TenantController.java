package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Tenant;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
public class TenantController {
    private final TenantRepository tenantRepository;
    private final CollegeRepository collegeRepository;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<TenantResponse>>> listTenants() {
        List<TenantResponse> tenants = tenantRepository.findAll().stream()
                .map(tenant -> {
                    List<College> activeColleges = collegeRepository.findByTenantTenantIdAndIsDeletedFalse(tenant.getTenantId());
                    return new TenantResponse(
                            tenant.getTenantId(),
                            tenant.getTenantId(),
                            tenant.getName(),
                            activeColleges.isEmpty() ? "INACTIVE" : "ACTIVE",
                            tenant.getCreatedAt(),
                            activeColleges.stream().map(College::getId).findFirst().orElse(null),
                            activeColleges.size()
                    );
                })
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(tenants));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(@Valid @RequestBody CreateTenantRequest request) {
        String tenantId = request.tenantId().trim().toLowerCase(Locale.ROOT);
        if (tenantRepository.existsById(tenantId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.<TenantResponse>error("Tenant ID already exists"));
        }
        String code = tenantId.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_-]", "-");
        if (collegeRepository.existsByCode(code)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.<TenantResponse>error("Institution code already exists"));
        }

        Tenant tenant = new Tenant();
        tenant.setTenantId(tenantId);
        tenant.setName(request.name().trim());
        tenantRepository.save(tenant);

        College college = College.builder()
                .tenant(tenant)
                .code(code)
                .name(request.name().trim())
                .build();
        College savedCollege = collegeRepository.save(college);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                new TenantResponse(tenantId, tenantId, tenant.getName(), "ACTIVE", tenant.getCreatedAt(), savedCollege.getId(), 1),
                "Tenant and institution provisioned"));
    }

    @PutMapping("/{tenantId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<TenantResponse>> updateTenant(
            @PathVariable String tenantId,
            @Valid @RequestBody UpdateTenantRequest request
    ) {
        String normalizedId = tenantId.trim().toLowerCase(Locale.ROOT);
        Tenant tenant = tenantRepository.findById(normalizedId).orElse(null);
        if (tenant == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Tenant not found: " + normalizedId));
        }

        tenant.setName(request.name().trim());
        tenantRepository.save(tenant);

        List<College> activeColleges = collegeRepository.findByTenantTenantIdAndIsDeletedFalse(normalizedId);
        return ResponseEntity.ok(ApiResponse.ok(
                new TenantResponse(
                        tenant.getTenantId(),
                        tenant.getTenantId(),
                        tenant.getName(),
                        activeColleges.isEmpty() ? "INACTIVE" : "ACTIVE",
                        tenant.getCreatedAt(),
                        activeColleges.stream().map(College::getId).findFirst().orElse(null),
                        activeColleges.size()
                ),
                "Tenant updated successfully"
        ));
    }

    @DeleteMapping("/{tenantId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteTenant(@PathVariable String tenantId) {
        String normalizedId = tenantId.trim().toLowerCase(Locale.ROOT);
        if ("default".equals(normalizedId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("The default platform tenant cannot be deleted."));
        }
        Tenant tenant = tenantRepository.findById(normalizedId).orElse(null);
        if (tenant == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Tenant not found: " + normalizedId));
        }

        List<College> activeColleges = collegeRepository.findByTenantTenantIdAndIsDeletedFalse(normalizedId);
        for (College college : activeColleges) {
            college.setDeleted(true);
            collegeRepository.save(college);
        }

        try {
            tenantRepository.delete(tenant);
            tenantRepository.flush();
            return ResponseEntity.ok(ApiResponse.message("Tenant removed successfully"));
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.ok(ApiResponse.message(
                    "Tenant's active institutions were deactivated (record retained due to historical data references)."
            ));
        }
    }

    public record CreateTenantRequest(
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9][a-zA-Z0-9_-]{1,49}") String tenantId,
            @NotBlank @Size(max = 255) String name) { }

    public record UpdateTenantRequest(
            @NotBlank @Size(max = 255) String name) { }

    public record TenantResponse(
            String id,
            String tenantId,
            String name,
            String status,
            Instant createdAt,
            Long collegeId,
            int collegesCount) { }
}
