package in.college.erp.modules.academic.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.ProgramDto;
import in.college.erp.modules.academic.dto.ProgramRequest;

import java.util.List;
import java.util.UUID;

public interface ProgramService {

    List<ProgramDto> getProgramsByDepartment(Long departmentId);

    PagedResponse<ProgramDto> getProgramsByDepartment(Long departmentId, int page, int size, String sortBy, String sortDirection);

    List<ProgramDto> getProgramsByCollege(Long collegeId);

    PagedResponse<ProgramDto> getProgramsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection);

    ProgramDto getProgramByPublicId(UUID publicId);

    ProgramDto getProgramById(Long id);

    ProgramDto createProgram(ProgramRequest request);

    ProgramDto updateProgram(UUID publicId, ProgramRequest request);

    void deleteProgram(UUID publicId);
}
