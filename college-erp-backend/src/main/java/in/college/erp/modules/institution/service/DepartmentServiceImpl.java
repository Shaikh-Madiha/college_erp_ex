package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.institution.dto.DepartmentDto;
import in.college.erp.modules.institution.dto.DepartmentRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final CollegeRepository collegeRepository;
    private final UserRepository userRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentDto> getDepartmentsByCollege(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        List<Department> departments = departmentRepository.findByCollegeIdAndIsDeletedFalse(collegeId);
        User currentUser = isolationService.getCurrentUser();
        if (currentUser != null && isolationService.getRoleTier(currentUser) <= 3) {
            Long deptId = isolationService.resolveUserDepartmentId(currentUser);
            departments = deptId == null ? List.of() : departments.stream().filter(d -> deptId.equals(d.getId())).toList();
        }
        return departments.stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<DepartmentDto> getDepartmentsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        User currentUser = isolationService.getCurrentUser();
        if (currentUser != null && isolationService.getRoleTier(currentUser) <= 3) {
            Long deptId = isolationService.resolveUserDepartmentId(currentUser);
            if (deptId == null) {
                return PagedResponse.of(Page.empty(pageable), this::mapToDto);
            }
            List<DepartmentDto> single = departmentRepository.findByIdAndIsDeletedFalse(deptId)
                    .filter(d -> collegeId.equals(d.getCollege().getId()))
                    .map(this::mapToDto)
                    .stream().toList();
            return PagedResponse.<DepartmentDto>builder()
                    .content(single)
                    .pageNumber(0)
                    .pageSize(size)
                    .totalElements(single.size())
                    .totalPages(single.isEmpty() ? 0 : 1)
                    .isLast(true)
                    .isFirst(true)
                    .build();
        }
        Page<Department> deptPage = departmentRepository.findByCollegeIdAndIsDeletedFalse(collegeId, pageable);
        return PagedResponse.of(deptPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<DepartmentDto> getDepartmentsForAuthorizedColleges(int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Long userId = isolationService.getCurrentUserId();
        if (userId == null) {
            return PagedResponse.of(departmentRepository.findByIsDeletedFalse(pageable), this::mapToDto);
        }
        List<Long> authorizedCollegeIds = isolationService.getAuthorizedCollegeIds(userId);
        if (authorizedCollegeIds.isEmpty()) {
            return PagedResponse.of(Page.empty(pageable), this::mapToDto);
        }
        Page<Department> deptPage = departmentRepository.findByCollegeIdInAndIsDeletedFalse(authorizedCollegeIds, pageable);
        return PagedResponse.of(deptPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDto getDepartmentByPublicId(UUID publicId) {
        Department department = departmentRepository.findByPublicId(publicId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        return mapToDto(department);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDto getDepartmentById(Long id) {
        Department department = departmentRepository.findById(id)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        return mapToDto(department);
    }

    @Override
    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest request) {
        Long collegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findById(collegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", collegeId));

        if (departmentRepository.existsByCollegeIdAndCode(collegeId, request.getCode().trim().toUpperCase())) {
            throw new IllegalArgumentException("Department with code '" + request.getCode() + "' already exists in this college");
        }

        User hodUser = null;
        if (request.getHodUserId() != null) {
            hodUser = userRepository.findById(request.getHodUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getHodUserId()));
            if (hodUser.getCollege() != null && !isolationService.hasAccessToCollege(hodUser.getId(), college.getId())) {
                throw new IllegalArgumentException("Assigned HOD user does not belong to this college");
            }
        }

        Department department = Department.builder()
                .college(college)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .hodUser(hodUser)
                .build();
        department.setTenantId(college.getTenantId());

        Department savedDepartment = departmentRepository.save(department);
        log.info("Created new Department: code={}, collegeId={}", savedDepartment.getCode(), college.getId());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("DEPARTMENT")
                .action("CREATED")
                .entityId(savedDepartment.getId())
                .entityPublicId(savedDepartment.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .departmentId(savedDepartment.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Department created: " + savedDepartment.getName())
                .build());
        return mapToDto(savedDepartment);
    }

    @Override
    @Transactional
    public DepartmentDto updateDepartment(UUID publicId, DepartmentRequest request) {
        Department department = departmentRepository.findByPublicId(publicId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        if (request.getCollegeId() != null) {
            isolationService.validateCurrentUserAccessToCollege(request.getCollegeId());
            if (!request.getCollegeId().equals(department.getCollege().getId())) {
                throw new IllegalArgumentException("Cannot reassign department to a different college");
            }
        }

        if (!department.getCode().equalsIgnoreCase(request.getCode().trim()) &&
                departmentRepository.existsByCollegeIdAndCode(department.getCollege().getId(), request.getCode().trim().toUpperCase())) {
            throw new IllegalArgumentException("Department with code '" + request.getCode() + "' already exists in this college");
        }

        User hodUser = null;
        if (request.getHodUserId() != null) {
            hodUser = userRepository.findById(request.getHodUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getHodUserId()));
            if (hodUser.getCollege() != null && !isolationService.hasAccessToCollege(hodUser.getId(), department.getCollege().getId())) {
                throw new IllegalArgumentException("Assigned HOD user does not belong to this college");
            }
        }

        department.setCode(request.getCode().trim().toUpperCase());
        department.setName(request.getName().trim());
        department.setHodUser(hodUser);

        Department updated = departmentRepository.save(department);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("DEPARTMENT")
                .action("UPDATED")
                .entityId(updated.getId())
                .entityPublicId(updated.getPublicId())
                .tenantId(updated.getCollege().getTenantId())
                .collegeId(updated.getCollege().getId())
                .departmentId(updated.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Department updated: " + updated.getName())
                .build());
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteDepartment(UUID publicId) {
        Department department = departmentRepository.findByPublicId(publicId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());

        department.setDeleted(true);
        departmentRepository.save(department);
        log.info("Soft-deleted Department: code={}, id={}", department.getCode(), department.getId());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("DEPARTMENT")
                .action("DELETED")
                .entityId(department.getId())
                .entityPublicId(department.getPublicId())
                .tenantId(department.getCollege().getTenantId())
                .collegeId(department.getCollege().getId())
                .departmentId(department.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Department removed: " + department.getName())
                .build());
    }

    private DepartmentDto mapToDto(Department department) {
        String hodName = null;
        Long hodId = null;
        if (department.getHodUser() != null) {
            hodId = department.getHodUser().getId();
            hodName = department.getHodUser().getFirstName() + " " +
                    (department.getHodUser().getLastName() != null ? department.getHodUser().getLastName() : "");
        }

        return DepartmentDto.builder()
                .id(department.getId())
                .publicId(department.getPublicId())
                .collegeId(department.getCollege().getId())
                .collegeCode(department.getCollege().getCode())
                .collegeName(department.getCollege().getName())
                .universityId(department.getCollege().getUniversity() != null ? department.getCollege().getUniversity().getId() : null)
                .universityCode(department.getCollege().getUniversity() != null ? department.getCollege().getUniversity().getUniversityCode() : null)
                .universityName(department.getCollege().getUniversity() != null ? department.getCollege().getUniversity().getUniversityName() : null)
                .code(department.getCode())
                .name(department.getName())
                .hodUserId(hodId)
                .hodName(hodName != null ? hodName.trim() : null)
                .createdAt(department.getCreatedAt())
                .updatedAt(department.getUpdatedAt())
                .build();
    }
}
