package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.dto.AcademicYearDto;
import in.college.erp.modules.academic.dto.AcademicYearRequest;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AcademicYearServiceImpl implements AcademicYearService {

    private final AcademicYearRepository academicYearRepository;
    private final CollegeRepository collegeRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<AcademicYearDto> getAcademicYears(Long collegeId) {
        if (collegeId != null) {
            isolationService.validateCurrentUserAccessToCollege(collegeId);
        }
        List<AcademicYear> list = collegeId != null ?
                academicYearRepository.findByCollegeId(collegeId) :
                academicYearRepository.findAll();

        return list.stream()
                .filter(a -> !a.isDeleted())
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicYearDto getAcademicYearByPublicId(UUID publicId) {
        AcademicYear academicYear = academicYearRepository.findByPublicId(publicId)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "publicId", publicId));
        if (academicYear.getCollege() != null) {
            isolationService.validateCurrentUserAccessToCollege(academicYear.getCollege().getId());
        }
        return mapToDto(academicYear);
    }

    @Override
    @Transactional
    public AcademicYearDto createAcademicYear(AcademicYearRequest request) {
        College college = null;
        if (request.getCollegeId() != null) {
            isolationService.validateCurrentUserAccessToCollege(request.getCollegeId());
            college = collegeRepository.findById(request.getCollegeId())
                    .filter(c -> !c.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));
        }

        AcademicYear academicYear = AcademicYear.builder()
                .college(college)
                .yearName(request.getYearName().trim())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isCurrent(request.isCurrent())
                .build();

        if (college != null) {
            academicYear.setTenantId(college.getTenantId());
        }

        AcademicYear saved = academicYearRepository.save(academicYear);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public AcademicYearDto setCurrentAcademicYear(UUID publicId) {
        AcademicYear target = academicYearRepository.findByPublicId(publicId)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "publicId", publicId));
        if (target.getCollege() != null) {
            isolationService.validateCurrentUserAccessToCollege(target.getCollege().getId());
        }

        academicYearRepository.findByIsCurrentTrue().ifPresent(current -> {
            current.setCurrent(false);
            academicYearRepository.save(current);
        });

        target.setCurrent(true);
        AcademicYear saved = academicYearRepository.save(target);
        return mapToDto(saved);
    }

    private AcademicYearDto mapToDto(AcademicYear year) {
        return AcademicYearDto.builder()
                .id(year.getId())
                .publicId(year.getPublicId())
                .collegeId(year.getCollege() != null ? year.getCollege().getId() : null)
                .collegeCode(year.getCollege() != null ? year.getCollege().getCode() : null)
                .yearName(year.getYearName())
                .startDate(year.getStartDate())
                .endDate(year.getEndDate())
                .isCurrent(year.isCurrent())
                .createdAt(year.getCreatedAt())
                .build();
    }
}
