package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.UniversityDto;
import in.college.erp.modules.institution.dto.UniversityRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.University;
import in.college.erp.modules.institution.entity.UniversityType;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.UniversityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UniversityServiceImpl implements UniversityService {

    private final UniversityRepository universityRepository;
    private final CollegeRepository collegeRepository;

    @Override
    @Transactional(readOnly = true)
    public List<UniversityDto> getUniversities(String state, UniversityType universityType, String district, boolean activeOnly) {
        String normalizedState = StringUtils.hasText(state) ? state.trim().toLowerCase(Locale.ROOT) : null;
        String normalizedDistrict = StringUtils.hasText(district) ? district.trim().toLowerCase(Locale.ROOT) : null;

        Specification<University> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (normalizedState != null) {
                predicates.add(cb.equal(cb.lower(root.get("state")), normalizedState));
            }
            if (universityType != null) {
                predicates.add(cb.equal(root.get("universityType"), universityType));
            }
            if (normalizedDistrict != null) {
                predicates.add(cb.equal(cb.lower(root.get("district")), normalizedDistrict));
            }
            if (activeOnly) {
                predicates.add(cb.isTrue(root.get("isActive")));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return universityRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "universityName")).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UniversityDto getUniversityByPublicId(UUID publicId) {
        University university = universityRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("University", "publicId", publicId));
        return mapToDto(university);
    }

    @Override
    @Transactional(readOnly = true)
    public UniversityDto getUniversityById(Long id) {
        University university = universityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("University", "id", id));
        return mapToDto(university);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CollegeDto> getAffiliatedColleges(Long universityId) {
        if (!universityRepository.existsById(universityId)) {
            throw new ResourceNotFoundException("University", "id", universityId);
        }
        return collegeRepository.findByUniversityIdAndIsDeletedFalse(universityId).stream()
                .map(this::mapCollegeToDto)
                .toList();
    }

    @Override
    @Transactional
    public UniversityDto createUniversity(UniversityRequest request) {
        String code = request.getUniversityCode().trim().toUpperCase(Locale.ROOT);
        if (universityRepository.existsByUniversityCode(code)) {
            throw new IllegalArgumentException("University with code '" + code + "' already exists");
        }

        University university = University.builder()
                .universityName(request.getUniversityName().trim())
                .universityCode(code)
                .state(StringUtils.hasText(request.getState()) ? request.getState().trim() : "Gujarat")
                .district(request.getDistrict().trim())
                .universityType(request.getUniversityType())
                .website(trimOrNull(request.getWebsite()))
                .sourceUrl(trimOrNull(request.getSourceUrl()))
                .isActive(request.getIsActive() == null || request.getIsActive())
                .build();

        University saved = universityRepository.save(university);
        log.info("Created University: code={}, id={}", saved.getUniversityCode(), saved.getId());
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public UniversityDto updateUniversity(UUID publicId, UniversityRequest request) {
        University university = universityRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("University", "publicId", publicId));

        String code = request.getUniversityCode().trim().toUpperCase(Locale.ROOT);
        if (!university.getUniversityCode().equalsIgnoreCase(code) && universityRepository.existsByUniversityCode(code)) {
            throw new IllegalArgumentException("University with code '" + code + "' already exists");
        }

        university.setUniversityName(request.getUniversityName().trim());
        university.setUniversityCode(code);
        university.setState(StringUtils.hasText(request.getState()) ? request.getState().trim() : university.getState());
        university.setDistrict(request.getDistrict().trim());
        university.setUniversityType(request.getUniversityType());
        university.setWebsite(trimOrNull(request.getWebsite()));
        university.setSourceUrl(trimOrNull(request.getSourceUrl()));
        if (request.getIsActive() != null) {
            university.setIsActive(request.getIsActive());
        }

        University updated = universityRepository.save(university);
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deactivateUniversity(UUID publicId) {
        University university = universityRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("University", "publicId", publicId));
        university.setIsActive(false);
        universityRepository.save(university);
        log.info("Deactivated University: code={}, id={}", university.getUniversityCode(), university.getId());
    }

    private UniversityDto mapToDto(University u) {
        long collegesCount = collegeRepository.countByUniversityIdAndIsDeletedFalse(u.getId());
        return UniversityDto.builder()
                .id(u.getId())
                .publicId(u.getPublicId())
                .universityName(u.getUniversityName())
                .universityCode(u.getUniversityCode())
                .state(u.getState())
                .district(u.getDistrict())
                .universityType(u.getUniversityType())
                .website(u.getWebsite())
                .sourceUrl(u.getSourceUrl())
                .isActive(u.getIsActive())
                .collegesCount(collegesCount)
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt())
                .build();
    }

    private CollegeDto mapCollegeToDto(College college) {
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

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
