package in.college.erp.modules.academic.service;

import in.college.erp.modules.academic.dto.AcademicYearDto;
import in.college.erp.modules.academic.dto.AcademicYearRequest;

import java.util.List;
import java.util.UUID;

public interface AcademicYearService {

    List<AcademicYearDto> getAcademicYears(Long collegeId);

    AcademicYearDto getAcademicYearByPublicId(UUID publicId);

    AcademicYearDto createAcademicYear(AcademicYearRequest request);

    AcademicYearDto setCurrentAcademicYear(UUID publicId);
}
