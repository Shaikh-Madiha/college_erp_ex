package in.college.erp.modules.institution.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.institution.dto.DepartmentDto;
import in.college.erp.modules.institution.dto.DepartmentRequest;

import java.util.List;
import java.util.UUID;

public interface DepartmentService {

    List<DepartmentDto> getDepartmentsByCollege(Long collegeId);

    PagedResponse<DepartmentDto> getDepartmentsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection);

    PagedResponse<DepartmentDto> getDepartmentsForAuthorizedColleges(int page, int size, String sortBy, String sortDirection);

    DepartmentDto getDepartmentByPublicId(UUID publicId);

    DepartmentDto getDepartmentById(Long id);

    DepartmentDto createDepartment(DepartmentRequest request);

    DepartmentDto updateDepartment(UUID publicId, DepartmentRequest request);

    void deleteDepartment(UUID publicId);
}
