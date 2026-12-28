package in.college.erp.modules.academic.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.AllocationDto;
import in.college.erp.modules.academic.dto.AllocationRequest;
import in.college.erp.modules.academic.dto.CourseDto;
import in.college.erp.modules.academic.dto.CourseRequest;

import java.util.List;
import java.util.UUID;

public interface CourseService {

    PagedResponse<CourseDto> getCourses(
            Long collegeId,
            Long departmentId,
            Long programId,
            Integer semesterNumber,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDirection
    );

    CourseDto getCourseByPublicId(UUID publicId);

    CourseDto getCourseById(Long id);

    List<CourseDto> getCoursesByDepartment(Long departmentId);

    CourseDto createCourse(CourseRequest request);

    CourseDto updateCourse(UUID publicId, CourseRequest request);

    void deleteCourse(UUID publicId);

    AllocationDto allocateFaculty(AllocationRequest request);

    List<AllocationDto> getAllocationsByFaculty(Long facultyId);

    List<AllocationDto> getAllocationsByCourse(Long courseId);

    List<AllocationDto> getAllocationsByCollege(Long collegeId);

    void removeAllocation(UUID publicId);
}
