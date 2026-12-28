package in.college.erp.modules.academic.service;

import in.college.erp.modules.academic.dto.BulkCohortEnrollmentRequest;
import in.college.erp.modules.academic.dto.CourseEnrollmentDto;
import in.college.erp.modules.academic.dto.CourseEnrollmentRequest;

import java.util.List;
import java.util.UUID;

public interface CourseEnrollmentService {

    List<CourseEnrollmentDto> getEnrollmentsByStudent(Long studentId);

    List<CourseEnrollmentDto> getEnrollmentsByCourse(Long courseId);

    List<CourseEnrollmentDto> getEnrollmentsByCollege(Long collegeId);

    CourseEnrollmentDto enrollStudent(CourseEnrollmentRequest request);

    int bulkEnrollCohort(BulkCohortEnrollmentRequest request);

    void dropEnrollment(UUID publicId);
}
