package in.college.erp.modules.institution.service;

import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.UniversityDto;
import in.college.erp.modules.institution.dto.UniversityRequest;
import in.college.erp.modules.institution.entity.UniversityType;

import java.util.List;
import java.util.UUID;

public interface UniversityService {

    List<UniversityDto> getUniversities(String state, UniversityType universityType, String district, boolean activeOnly);

    UniversityDto getUniversityByPublicId(UUID publicId);

    UniversityDto getUniversityById(Long id);

    List<CollegeDto> getAffiliatedColleges(Long universityId);

    UniversityDto createUniversity(UniversityRequest request);

    UniversityDto updateUniversity(UUID publicId, UniversityRequest request);

    void deactivateUniversity(UUID publicId);
}
