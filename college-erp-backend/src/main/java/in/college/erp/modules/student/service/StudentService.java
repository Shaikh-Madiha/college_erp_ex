package in.college.erp.modules.student.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.student.dto.StudentDocumentDto;
import in.college.erp.modules.student.dto.StudentDto;
import in.college.erp.modules.student.dto.StudentRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface StudentService {

    PagedResponse<StudentDto> getStudents(
            Long collegeId,
            Long programId,
            Long sectionId,
            Integer semester,
            String status,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDirection
    );

    StudentDto getStudentByPublicId(UUID publicId);

    StudentDto getStudentById(Long id);

    StudentDto getStudentByEnrolmentNo(String enrolmentNo);

    StudentDto createStudent(StudentRequest request);

    StudentDto updateStudent(UUID publicId, StudentRequest request);

    void deleteStudent(UUID publicId);

    String uploadStudentPhoto(UUID publicId, MultipartFile file);

    StudentDocumentDto uploadDocument(UUID publicId, String documentType, MultipartFile file);

    List<StudentDocumentDto> getStudentDocuments(UUID publicId);

    String generateEnrolmentNumber(Long collegeId, Long programId);
}
