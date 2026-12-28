package in.college.erp.modules.institution.service;

import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.CollegeRequest;

import java.util.List;
import java.util.UUID;

public interface CollegeService {

    List<CollegeDto> getAllColleges();

    CollegeDto getCollegeByPublicId(UUID publicId);

    CollegeDto getCollegeById(Long id);

    CollegeDto createCollege(CollegeRequest request);

    CollegeDto updateCollege(UUID publicId, CollegeRequest request);

    void deleteCollege(UUID publicId);
}
