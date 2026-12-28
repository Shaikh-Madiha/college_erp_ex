package in.college.erp.modules.faculty.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.dto.FacultyDto;
import in.college.erp.modules.faculty.dto.FacultyRequest;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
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

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FacultyServiceImpl implements FacultyService {

    private final FacultyRepository facultyRepository;
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<FacultyDto> getFaculty(
            Long collegeId,
            Long departmentId,
            String designation,
            String status,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDirection
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        Long effectiveDepartmentId = isolationService.resolveEffectiveDepartmentId(departmentId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmedSearch = (search != null && !search.trim().isEmpty()) ? "%" + search.trim().toLowerCase() + "%" : null;
        String normalizedStatus = (status != null && !status.trim().isEmpty()) ? status.trim().toUpperCase() : null;

        Page<Faculty> facultyPage = facultyRepository.searchFaculty(
                effectiveCollegeId, effectiveDepartmentId, designation, normalizedStatus, trimmedSearch, pageable
        );
        return PagedResponse.of(facultyPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public FacultyDto getFacultyByPublicId(UUID publicId) {
        Faculty faculty = facultyRepository.findByPublicId(publicId)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(faculty.getDepartment().getId());
        return mapToDto(faculty);
    }

    @Override
    @Transactional(readOnly = true)
    public FacultyDto getFacultyById(Long id) {
        Faculty faculty = facultyRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with ID: " + id));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(faculty.getDepartment().getId());
        return mapToDto(faculty);
    }

    @Override
    @Transactional(readOnly = true)
    public FacultyDto getFacultyByEmployeeId(String employeeId) {
        Faculty faculty = facultyRepository.findByEmployeeIdAndIsDeletedFalse(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with Employee ID: " + employeeId));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(faculty.getDepartment().getId());
        return mapToDto(faculty);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyDto> getFacultyByDepartment(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(department.getId());

        return facultyRepository.findByDepartmentIdAndIsDeletedFalse(departmentId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional
    public FacultyDto createFaculty(FacultyRequest request) {
        Long collegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findById(collegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College not found with ID: " + collegeId));

        Department department = departmentRepository.findById(request.getDepartmentId())
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + request.getDepartmentId()));

        if (!department.getCollege().getId().equals(collegeId)) {
            throw new IllegalArgumentException("Department does not belong to the target College");
        }
        isolationService.validateCurrentUserAccessToDepartment(department.getId());

        String employeeId = request.getEmployeeId();
        if (employeeId == null || employeeId.trim().isEmpty()) {
            employeeId = generateEmployeeId(collegeId, department.getId());
        } else if (facultyRepository.existsByEmployeeId(employeeId)) {
            throw new IllegalArgumentException("Faculty with employee ID " + employeeId + " already exists");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (facultyRepository.existsByEmailAndIsDeletedFalse(normalizedEmail)) {
            throw new IllegalArgumentException("Faculty with email " + normalizedEmail + " already exists");
        }

        User account = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (account != null) {
            boolean facultyRole = account.getRoles().stream().anyMatch(role -> "ROLE_FACULTY".equals(role.getName()));
            if (account.isDeleted() || !"ACTIVE".equalsIgnoreCase(account.getStatus()) || !facultyRole
                    || account.getCollege() == null || !collegeId.equals(account.getCollege().getId())) {
                throw new IllegalArgumentException("The email belongs to an account that is not a Faculty account for this institute");
            }
            if (facultyRepository.findByUserId(account.getId()).isPresent()) {
                throw new IllegalArgumentException("This Faculty account is already linked to a faculty profile");
            }
        }

        LocalDate joiningDate = request.getJoiningDate() != null ? request.getJoiningDate() : LocalDate.now();

        Faculty faculty = Faculty.builder()
                .user(account)
                .college(college)
                .department(department)
                .employeeId(employeeId)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(normalizedEmail)
                .phoneNumber(request.getPhoneNumber())
                .designation(request.getDesignation())
                .qualification(request.getQualification())
                .specialization(request.getSpecialization())
                .joiningDate(joiningDate)
                .status(request.getStatus() != null ? request.getStatus().toUpperCase() : "ACTIVE")
                .build();
        faculty.setTenantId(college.getTenantId());

        if (account != null) {
            account.setCollege(college);
            account.setDepartment(department);
            userRepository.save(account);
        }

        Faculty saved = facultyRepository.save(faculty);
        log.info("Registered new faculty member: {} (Emp ID: {})", saved.getFirstName(), saved.getEmployeeId());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("FACULTY")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .departmentId(department.getId())
                .facultyUserId(saved.getUser() != null ? saved.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Faculty added: " + saved.getFirstName() + " (" + saved.getEmployeeId() + ")")
                .build());
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public FacultyDto updateFaculty(UUID publicId, FacultyRequest request) {
        Faculty faculty = facultyRepository.findByPublicId(publicId)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(faculty.getDepartment().getId());

        if (request.getDepartmentId() != null && !request.getDepartmentId().equals(faculty.getDepartment().getId())) {
            Department department = departmentRepository.findById(request.getDepartmentId())
                    .filter(d -> !d.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + request.getDepartmentId()));
            if (!department.getCollege().getId().equals(faculty.getCollege().getId())) {
                throw new IllegalArgumentException("Department does not belong to the faculty member's college");
            }
            isolationService.validateCurrentUserAccessToDepartment(department.getId());
            faculty.setDepartment(department);
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (!faculty.getEmail().equalsIgnoreCase(normalizedEmail)
                && facultyRepository.existsByEmailAndIsDeletedFalse(normalizedEmail)) {
            throw new IllegalArgumentException("Faculty with email " + normalizedEmail + " already exists");
        }
        if (faculty.getUser() != null) {
            userRepository.findByEmail(normalizedEmail)
                    .filter(existing -> !existing.getId().equals(faculty.getUser().getId()))
                    .ifPresent(existing -> { throw new IllegalArgumentException("Email is already used by another login account"); });
            faculty.getUser().setEmail(normalizedEmail);
            faculty.getUser().setFirstName(request.getFirstName().trim());
            faculty.getUser().setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
            faculty.getUser().setPhoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null);
            faculty.getUser().setCollege(faculty.getCollege());
            faculty.getUser().setDepartment(faculty.getDepartment());
            userRepository.save(faculty.getUser());
        }

        faculty.setFirstName(request.getFirstName().trim());
        faculty.setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
        faculty.setEmail(normalizedEmail);
        faculty.setPhoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null);
        faculty.setDesignation(request.getDesignation());
        if (request.getQualification() != null) faculty.setQualification(request.getQualification());
        if (request.getSpecialization() != null) faculty.setSpecialization(request.getSpecialization());
        if (request.getJoiningDate() != null) faculty.setJoiningDate(request.getJoiningDate());
        if (request.getStatus() != null) faculty.setStatus(request.getStatus().toUpperCase());

        Faculty updated = facultyRepository.save(faculty);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("FACULTY")
                .action("UPDATED")
                .entityId(updated.getId())
                .entityPublicId(updated.getPublicId())
                .tenantId(updated.getCollege().getTenantId())
                .collegeId(updated.getCollege().getId())
                .departmentId(updated.getDepartment().getId())
                .facultyUserId(updated.getUser() != null ? updated.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Faculty updated: " + updated.getFirstName() + " (" + updated.getEmployeeId() + ")")
                .build());
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteFaculty(UUID publicId) {
        Faculty faculty = facultyRepository.findByPublicId(publicId)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(faculty.getDepartment().getId());
        faculty.setDeleted(true);
        facultyRepository.save(faculty);
        log.info("Soft-deleted faculty with publicId: {}", publicId);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("FACULTY")
                .action("DELETED")
                .entityId(faculty.getId())
                .entityPublicId(faculty.getPublicId())
                .tenantId(faculty.getCollege().getTenantId())
                .collegeId(faculty.getCollege().getId())
                .departmentId(faculty.getDepartment().getId())
                .facultyUserId(faculty.getUser() != null ? faculty.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Faculty removed: " + faculty.getFirstName() + " (" + faculty.getEmployeeId() + ")")
                .build());
    }

    @Override
    public String generateEmployeeId(Long collegeId, Long departmentId) {
        int currentYear = Year.now().getValue();
        long count = facultyRepository.countByCollegeIdAndDepartmentId(collegeId, departmentId) + 1;
        return String.format("FAC-%d-C%02d-D%02d-%03d", currentYear, collegeId, departmentId, count);
    }

    private FacultyDto mapToDto(Faculty faculty) {
        String fullName = faculty.getFirstName();
        if (faculty.getLastName() != null && !faculty.getLastName().isBlank()) {
            fullName += " " + faculty.getLastName();
        }

        return FacultyDto.builder()
                .id(faculty.getId())
                .publicId(faculty.getPublicId())
                .collegeId(faculty.getCollege().getId())
                .collegeName(faculty.getCollege().getName())
                .userId(faculty.getUser() != null ? faculty.getUser().getId() : null)
                .employeeId(faculty.getEmployeeId())
                .firstName(faculty.getFirstName())
                .lastName(faculty.getLastName())
                .fullName(fullName)
                .email(faculty.getEmail())
                .phoneNumber(faculty.getPhoneNumber())
                .departmentId(faculty.getDepartment().getId())
                .departmentCode(faculty.getDepartment().getCode())
                .departmentName(faculty.getDepartment().getName())
                .designation(faculty.getDesignation())
                .qualification(faculty.getQualification())
                .specialization(faculty.getSpecialization())
                .joiningDate(faculty.getJoiningDate())
                .status(faculty.getStatus())
                .createdAt(faculty.getCreatedAt())
                .updatedAt(faculty.getUpdatedAt())
                .build();
    }
}
