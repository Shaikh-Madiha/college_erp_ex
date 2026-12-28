package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.CollegeRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Tenant;
import in.college.erp.modules.institution.entity.UserCollege;
import in.college.erp.modules.institution.entity.University;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.TenantRepository;
import in.college.erp.modules.institution.repository.UserCollegeRepository;
import in.college.erp.modules.institution.repository.UniversityRepository;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CollegeServiceImpl implements CollegeService {

    private final CollegeRepository collegeRepository;
    private final TenantRepository tenantRepository;
    private final UniversityRepository universityRepository;
    private final InstitutionIsolationService isolationService;
    private final UserRepository userRepository;
    private final UserCollegeRepository userCollegeRepository;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public List<CollegeDto> getAllColleges() {
        Long userId = isolationService.getCurrentUserId();
        if (userId != null) {
            List<Long> authorizedCollegeIds = isolationService.getAuthorizedCollegeIds(userId);
            return collegeRepository.findAllByIsDeletedFalse().stream()
                    .filter(c -> authorizedCollegeIds.contains(c.getId()))
                    .sorted(Comparator.comparing(College::getId))
                    .map(this::mapToDto)
                    .toList();
        }
        return collegeRepository.findAllByIsDeletedFalse().stream()
                .sorted(Comparator.comparing(College::getId))
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CollegeDto getCollegeByPublicId(UUID publicId) {
        College college = collegeRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(college.getId());
        return mapToDto(college);
    }

    @Override
    @Transactional(readOnly = true)
    public CollegeDto getCollegeById(Long id) {
        isolationService.validateCurrentUserAccessToCollege(id);
        College college = collegeRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", id));
        return mapToDto(college);
    }

    @Override
    @Transactional
    public CollegeDto createCollege(CollegeRequest request) {
        if (collegeRepository.existsByCode(request.getCode().trim().toUpperCase())) {
            throw new IllegalArgumentException("College with code '" + request.getCode() + "' already exists");
        }

        Long currentUserId = isolationService.getCurrentUserId();
        User currentUser = currentUserId == null ? null : userRepository.findById(currentUserId).orElse(null);
        boolean tenantAdmin = currentUser != null && !isolationService.isSuperAdmin(currentUser)
                && currentUser.getRoles().stream()
                .anyMatch(role -> "ROLE_TENANT_ADMIN".equalsIgnoreCase(role.getName()));

        String tenantId = StringUtils.hasText(request.getTenantId()) ? request.getTenantId().trim() : "default";
        if (tenantAdmin) {
            if (currentUser.getCollege() == null || currentUser.getCollege().getTenant() == null) {
                throw new IllegalArgumentException("Tenant admin is not linked to an institution tenant");
            }
            String callerTenantId = currentUser.getCollege().getTenant().getTenantId();
            if (StringUtils.hasText(request.getTenantId()) && !callerTenantId.equals(request.getTenantId().trim())) {
                throw new IllegalArgumentException("Tenant admins can only add institutes within their own tenant");
            }
            tenantId = callerTenantId;
        }
        final String resolvedTenantId = tenantId;
        Tenant tenant = tenantRepository.findById(resolvedTenantId)
                .orElseGet(() -> {
                    Tenant newTenant = new Tenant();
                    newTenant.setTenantId(resolvedTenantId);
                    newTenant.setName(resolvedTenantId);
                    return tenantRepository.save(newTenant);
                });

        University university = null;
        if (request.getUniversityId() != null) {
            university = universityRepository.findById(request.getUniversityId())
                    .orElseThrow(() -> new ResourceNotFoundException("University", "id", request.getUniversityId()));
        }

        College college = College.builder()
                .tenant(tenant)
                .university(university)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .district(StringUtils.hasText(request.getDistrict()) ? request.getDistrict().trim() : null)
                .city(StringUtils.hasText(request.getCity()) ? request.getCity().trim() : null)
                .address(request.getAddress())
                .institutionType(StringUtils.hasText(request.getInstitutionType()) ? request.getInstitutionType().trim().toUpperCase() : null)
                .status(StringUtils.hasText(request.getStatus()) ? request.getStatus().trim().toUpperCase() : "ACTIVE")
                .email(request.getEmail())
                .phone(request.getPhone())
                .website(request.getWebsite())
                .sourceUrl(StringUtils.hasText(request.getSourceUrl()) ? request.getSourceUrl().trim() : null)
                .build();
        college.setTenantId(tenant.getTenantId());

        College savedCollege = collegeRepository.save(college);
        if (tenantAdmin && currentUser != null
                && !userCollegeRepository.existsByUserIdAndCollegeId(currentUser.getId(), savedCollege.getId())) {
            userCollegeRepository.save(UserCollege.builder()
                    .user(currentUser)
                    .college(savedCollege)
                    .isPrimary(false)
                    .build());
        }
        log.info("Created new College: code={}, id={}", savedCollege.getCode(), savedCollege.getId());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("COLLEGE")
                .action("CREATED")
                .entityId(savedCollege.getId())
                .entityPublicId(savedCollege.getPublicId())
                .tenantId(savedCollege.getTenantId())
                .collegeId(savedCollege.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("College created: " + savedCollege.getName())
                .build());
        return mapToDto(savedCollege);
    }

    @Override
    @Transactional
    public CollegeDto updateCollege(UUID publicId, CollegeRequest request) {
        College college = collegeRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(college.getId());

        if (!college.getCode().equalsIgnoreCase(request.getCode().trim()) &&
                collegeRepository.existsByCode(request.getCode().trim().toUpperCase())) {
            throw new IllegalArgumentException("College with code '" + request.getCode() + "' already exists");
        }

        if (request.getUniversityId() != null) {
            University university = universityRepository.findById(request.getUniversityId())
                    .orElseThrow(() -> new ResourceNotFoundException("University", "id", request.getUniversityId()));
            college.setUniversity(university);
        } else {
            college.setUniversity(null);
        }

        college.setCode(request.getCode().trim().toUpperCase());
        college.setName(request.getName().trim());
        college.setDistrict(StringUtils.hasText(request.getDistrict()) ? request.getDistrict().trim() : null);
        college.setCity(StringUtils.hasText(request.getCity()) ? request.getCity().trim() : null);
        college.setAddress(request.getAddress());
        college.setInstitutionType(StringUtils.hasText(request.getInstitutionType()) ? request.getInstitutionType().trim().toUpperCase() : null);
        if (StringUtils.hasText(request.getStatus())) {
            college.setStatus(request.getStatus().trim().toUpperCase());
        }
        college.setEmail(request.getEmail());
        college.setPhone(request.getPhone());
        college.setWebsite(request.getWebsite());
        college.setSourceUrl(StringUtils.hasText(request.getSourceUrl()) ? request.getSourceUrl().trim() : null);

        College updatedCollege = collegeRepository.save(college);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("COLLEGE")
                .action("UPDATED")
                .entityId(updatedCollege.getId())
                .entityPublicId(updatedCollege.getPublicId())
                .tenantId(updatedCollege.getTenantId())
                .collegeId(updatedCollege.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("College updated: " + updatedCollege.getName())
                .build());
        return mapToDto(updatedCollege);
    }

    @Override
    @Transactional
    public void deleteCollege(UUID publicId) {
        College college = collegeRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(college.getId());

        college.setDeleted(true);
        collegeRepository.save(college);
        log.info("Soft-deleted College: code={}, id={}", college.getCode(), college.getId());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("COLLEGE")
                .action("DELETED")
                .entityId(college.getId())
                .entityPublicId(college.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("College removed: " + college.getName())
                .build());
    }

    private CollegeDto mapToDto(College college) {
        University university = college.getUniversity();
        return CollegeDto.builder()
                .id(college.getId())
                .publicId(college.getPublicId())
                .tenantId(college.getTenantId())
                .universityId(university != null ? university.getId() : null)
                .universityCode(university != null ? university.getUniversityCode() : null)
                .universityName(university != null ? university.getUniversityName() : null)
                .code(college.getCode())
                .name(college.getName())
                .district(college.getDistrict())
                .city(college.getCity())
                .address(college.getAddress())
                .institutionType(college.getInstitutionType())
                .status(college.getStatus() != null ? college.getStatus() : "ACTIVE")
                .email(college.getEmail())
                .phone(college.getPhone())
                .website(college.getWebsite())
                .sourceUrl(college.getSourceUrl())
                .attendanceThreshold(college.getAttendanceThreshold() != null ? college.getAttendanceThreshold() : 75)
                .gradingScale(college.getGradingScale() != null ? college.getGradingScale() : "10_POINT_UGC")
                .allowLateSubmission(college.getAllowLateSubmission() == null || college.getAllowLateSubmission())
                .lateSubmissionPenaltyPercent(college.getLateSubmissionPenaltyPercent() != null ? college.getLateSubmissionPenaltyPercent() : 10)
                .enableOnlineExamProctoring(college.getEnableOnlineExamProctoring() == null || college.getEnableOnlineExamProctoring())
                .activeAcademicSession(college.getActiveAcademicSession() != null ? college.getActiveAcademicSession() : "2026-2027")
                .createdAt(college.getCreatedAt())
                .updatedAt(college.getUpdatedAt())
                .build();
    }
}
