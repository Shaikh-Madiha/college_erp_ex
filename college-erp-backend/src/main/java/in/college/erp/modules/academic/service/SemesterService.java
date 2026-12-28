package in.college.erp.modules.academic.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SemesterDto;
import in.college.erp.modules.academic.dto.SemesterRequest;

import java.util.List;
import java.util.UUID;

public interface SemesterService {

    List<SemesterDto> getSemestersByProgram(Long programId);

    PagedResponse<SemesterDto> getSemestersByProgram(Long programId, int page, int size, String sortBy, String sortDirection);

    List<SemesterDto> getSemestersByCollege(Long collegeId);

    PagedResponse<SemesterDto> getSemestersByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection);

    SemesterDto getSemesterByPublicId(UUID publicId);

    SemesterDto getSemesterById(Long id);

    SemesterDto createSemester(SemesterRequest request);

    SemesterDto updateSemester(UUID publicId, SemesterRequest request);

    void deleteSemester(UUID publicId);
}
