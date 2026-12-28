package in.college.erp.modules.faculty.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.faculty.dto.FacultyDto;
import in.college.erp.modules.faculty.dto.FacultyRequest;

import java.util.List;
import java.util.UUID;

public interface FacultyService {

    PagedResponse<FacultyDto> getFaculty(
            Long collegeId,
            Long departmentId,
            String designation,
            String status,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDirection
    );

    FacultyDto getFacultyByPublicId(UUID publicId);

    FacultyDto getFacultyById(Long id);

    FacultyDto getFacultyByEmployeeId(String employeeId);

    List<FacultyDto> getFacultyByDepartment(Long departmentId);

    FacultyDto createFaculty(FacultyRequest request);

    FacultyDto updateFaculty(UUID publicId, FacultyRequest request);

    void deleteFaculty(UUID publicId);

    String generateEmployeeId(Long collegeId, Long departmentId);
}
