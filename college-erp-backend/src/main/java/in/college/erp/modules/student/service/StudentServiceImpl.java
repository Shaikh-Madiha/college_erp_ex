package in.college.erp.modules.student.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Branch;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.BranchRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.file.service.FileStorageService;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.student.dto.StudentDocumentDto;
import in.college.erp.modules.student.dto.StudentDto;
import in.college.erp.modules.student.dto.StudentRequest;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.entity.StudentDocument;
import in.college.erp.modules.student.repository.StudentDocumentRepository;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final StudentDocumentRepository documentRepository;
    private final CollegeRepository collegeRepository;
    private final ProgramRepository programRepository;
    private final BranchRepository branchRepository;
    private final SectionRepository sectionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final InstitutionIsolationService isolationService;
    private final FileStorageService fileStorageService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StudentDto> getStudents(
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
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmedSearch = (search != null && !search.trim().isEmpty()) ? "%" + search.trim().toLowerCase() + "%" : null;
        String normalizedStatus = (status != null && !status.trim().isEmpty()) ? status.trim().toUpperCase() : null;

        User currentUser = isolationService.getCurrentUser();
        Page<Student> studentPage;
        if (currentUser != null && isolationService.isFacultyOnly(currentUser)) {
            Faculty faculty = isolationService.getCurrentFacultyEntity();
            List<Long> allocatedSectionIds = faculty == null ? List.of() : isolationService.getFacultyAllocatedSectionIds(faculty.getId());
            if (allocatedSectionIds.isEmpty()) {
                return PagedResponse.of(Page.empty(pageable), this::mapToDto);
            }
            studentPage = studentRepository.searchStudentsBySectionIds(
                    effectiveCollegeId, allocatedSectionIds, programId, sectionId, semester, normalizedStatus, trimmedSearch, pageable
            );
        } else if (currentUser != null && isolationService.isDepartmentScopedOnly(currentUser)) {
            Long effectiveDepartmentId = isolationService.resolveEffectiveDepartmentId(null);
            studentPage = studentRepository.searchStudentsScoped(
                    effectiveCollegeId, effectiveDepartmentId, programId, sectionId, semester, normalizedStatus, trimmedSearch, pageable
            );
        } else {
            studentPage = studentRepository.searchStudentsScoped(
                    effectiveCollegeId, null, programId, sectionId, semester, normalizedStatus, trimmedSearch, pageable
            );
        }

        return PagedResponse.of(studentPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDto getStudentByPublicId(UUID publicId) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        isolationService.assertFacultyCanAccessStudent(student);
        return mapToDto(student);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDto getStudentById(Long id) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + id));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        isolationService.assertFacultyCanAccessStudent(student);
        return mapToDto(student);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDto getStudentByEnrolmentNo(String enrolmentNo) {
        Student student = studentRepository.findByEnrolmentNoAndIsDeletedFalse(enrolmentNo)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with enrolment number: " + enrolmentNo));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        isolationService.assertFacultyCanAccessStudent(student);
        return mapToDto(student);
    }

    @Override
    @Transactional
    public StudentDto createStudent(StudentRequest request) {
        Long collegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findById(collegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College not found with ID: " + collegeId));

        Program program = programRepository.findById(request.getProgramId())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + request.getProgramId()));

        if (!program.getDepartment().getCollege().getId().equals(collegeId)) {
            throw new IllegalArgumentException("Selected Program does not belong to the target College");
        }
        isolationService.validateCurrentUserAccessToDepartment(program.getDepartment().getId());

        Branch branch = null;
        if (request.getBranchId() != null) {
            branch = branchRepository.findById(request.getBranchId())
                    .filter(b -> !b.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found with ID: " + request.getBranchId()));
            if (!branch.getProgram().getId().equals(program.getId())) {
                throw new IllegalArgumentException("Selected Branch does not belong to the target Program");
            }
        }

        Section section = null;
        if (request.getSectionId() != null) {
            section = sectionRepository.findById(request.getSectionId())
                    .filter(s -> !s.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Section not found with ID: " + request.getSectionId()));
            if (!section.getSemester().getProgram().getId().equals(program.getId())
                    || section.getSemester().getSemesterNumber() != (request.getCurrentSemester() != null ? request.getCurrentSemester() : 1)) {
                throw new IllegalArgumentException("Selected Section does not match the target Program and semester");
            }
        }

        AcademicYear academicYear = null;
        if (request.getAcademicYearId() != null) {
            academicYear = academicYearRepository.findById(request.getAcademicYearId())
                    .filter(ay -> !ay.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Academic Year not found with ID: " + request.getAcademicYearId()));
            if (academicYear.getCollege() != null && !academicYear.getCollege().getId().equals(collegeId)) {
                throw new IllegalArgumentException("Academic year does not belong to the target institution");
            }
        }

        String enrolmentNo = request.getEnrolmentNo();
        if (enrolmentNo == null || enrolmentNo.trim().isEmpty()) {
            enrolmentNo = generateEnrolmentNumber(collegeId, program.getId());
        } else if (studentRepository.existsByEnrolmentNo(enrolmentNo)) {
            throw new IllegalArgumentException("Student with enrolment number " + enrolmentNo + " already exists");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (studentRepository.existsByEmailAndIsDeletedFalse(normalizedEmail)) {
            throw new IllegalArgumentException("Student with email " + normalizedEmail + " already exists");
        }

        User account = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (account != null) {
            boolean studentRole = account.getRoles().stream().anyMatch(role -> "ROLE_STUDENT".equals(role.getName()));
            if (account.isDeleted() || !"ACTIVE".equalsIgnoreCase(account.getStatus()) || !studentRole
                    || account.getCollege() == null || !collegeId.equals(account.getCollege().getId())) {
                throw new IllegalArgumentException("The email belongs to an account that is not a Student account for this institute");
            }
            if (studentRepository.findByUserId(account.getId()).isPresent()) {
                throw new IllegalArgumentException("This Student account is already linked to a student profile");
            }
        }

        LocalDate admissionDate = request.getAdmissionDate() != null ? request.getAdmissionDate() : LocalDate.now();

        Student student = Student.builder()
                .user(account)
                .college(college)
                .department(program.getDepartment())
                .program(program)
                .branch(branch)
                .section(section)
                .academicYear(academicYear)
                .enrolmentNo(enrolmentNo)
                .rollNumber(request.getRollNumber())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(normalizedEmail)
                .phoneNumber(request.getPhoneNumber())
                .dob(request.getDob())
                .gender(request.getGender())
                .bloodGroup(request.getBloodGroup())
                .admissionDate(admissionDate)
                .currentSemester(request.getCurrentSemester() != null ? request.getCurrentSemester() : 1)
                .category(request.getCategory() != null ? request.getCategory() : "GENERAL")
                .status(request.getStatus() != null ? request.getStatus().toUpperCase() : "ACTIVE")
                .guardianName(request.getGuardianName())
                .guardianPhone(request.getGuardianPhone())
                .guardianEmail(request.getGuardianEmail())
                .guardianRelation(request.getGuardianRelation())
                .emergencyContact(request.getEmergencyContact())
                .address(request.getAddress())
                .photoUrl(request.getPhotoUrl())
                .build();
        student.setTenantId(college.getTenantId());

        if (account != null) {
            account.setCollege(college);
            account.setDepartment(program.getDepartment());
            userRepository.save(account);
        }

        Student saved = studentRepository.save(student);
        log.info("Registered new student: {} with Enrolment No: {}", saved.getFirstName(), saved.getEnrolmentNo());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("STUDENT")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .departmentId(saved.getDepartment().getId())
                .sectionId(saved.getSection() != null ? saved.getSection().getId() : null)
                .studentUserId(saved.getUser() != null ? saved.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Student added: " + saved.getFirstName() + " (" + saved.getEnrolmentNo() + ")")
                .build());
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public StudentDto updateStudent(UUID publicId, StudentRequest request) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));

        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);

        Program targetProgram = student.getProgram();
        if (request.getProgramId() != null && !request.getProgramId().equals(targetProgram.getId())) {
            targetProgram = programRepository.findByIdAndIsDeletedFalse(request.getProgramId())
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + request.getProgramId()));
            if (!targetProgram.getDepartment().getCollege().getId().equals(student.getCollege().getId())) {
                throw new IllegalArgumentException("Program does not belong to the student's institution");
            }
            isolationService.validateCurrentUserAccessToDepartment(targetProgram.getDepartment().getId());
            student.setProgram(targetProgram);
            student.setDepartment(targetProgram.getDepartment());
            if (request.getBranchId() == null) student.setBranch(null);
        }

        if (request.getBranchId() != null) {
            Branch branch = branchRepository.findById(request.getBranchId())
                    .filter(b -> !b.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found with ID: " + request.getBranchId()));
            if (!branch.getProgram().getId().equals(targetProgram.getId())) {
                throw new IllegalArgumentException("Branch does not belong to the student's program");
            }
            student.setBranch(branch);
        }

        if (request.getSectionId() != null) {
            Section section = sectionRepository.findById(request.getSectionId())
                    .filter(s -> !s.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Section not found with ID: " + request.getSectionId()));
            int targetSemester = request.getCurrentSemester() != null ? request.getCurrentSemester() : student.getCurrentSemester();
            if (!section.getSemester().getProgram().getId().equals(targetProgram.getId())
                    || section.getSemester().getSemesterNumber() != targetSemester) {
                throw new IllegalArgumentException("Section does not match the student's program and semester");
            }
            student.setSection(section);
        }

        int targetSemester = request.getCurrentSemester() != null ? request.getCurrentSemester() : student.getCurrentSemester();
        if (student.getSection() != null && (!student.getSection().getSemester().getProgram().getId().equals(targetProgram.getId())
                || student.getSection().getSemester().getSemesterNumber() != targetSemester)) {
            throw new IllegalArgumentException("Student's section does not match the selected program and semester");
        }

        if (request.getAcademicYearId() != null) {
            AcademicYear academicYear = academicYearRepository.findById(request.getAcademicYearId())
                    .filter(ay -> !ay.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Academic Year not found with ID: " + request.getAcademicYearId()));
            if (academicYear.getCollege() != null && !academicYear.getCollege().getId().equals(student.getCollege().getId())) {
                throw new IllegalArgumentException("Academic year does not belong to the student's institution");
            }
            student.setAcademicYear(academicYear);
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (!student.getEmail().equalsIgnoreCase(normalizedEmail)
                && studentRepository.existsByEmailAndIsDeletedFalse(normalizedEmail)) {
            throw new IllegalArgumentException("Student with email " + normalizedEmail + " already exists");
        }
        if (student.getUser() != null) {
            userRepository.findByEmail(normalizedEmail)
                    .filter(existing -> !existing.getId().equals(student.getUser().getId()))
                    .ifPresent(existing -> { throw new IllegalArgumentException("Email is already used by another login account"); });
            student.getUser().setEmail(normalizedEmail);
            student.getUser().setFirstName(request.getFirstName().trim());
            student.getUser().setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
            student.getUser().setPhoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null);
            student.getUser().setCollege(student.getCollege());
            student.getUser().setDepartment(targetProgram.getDepartment());
            userRepository.save(student.getUser());
        }

        student.setFirstName(request.getFirstName().trim());
        student.setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
        student.setEmail(normalizedEmail);
        student.setPhoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null);
        if (request.getDob() != null) student.setDob(request.getDob());
        if (request.getGender() != null) student.setGender(request.getGender());
        if (request.getBloodGroup() != null) student.setBloodGroup(request.getBloodGroup());
        if (request.getRollNumber() != null) student.setRollNumber(request.getRollNumber());
        if (request.getCurrentSemester() != null) student.setCurrentSemester(request.getCurrentSemester());
        if (request.getCategory() != null) student.setCategory(request.getCategory());
        if (request.getStatus() != null) student.setStatus(request.getStatus().toUpperCase());
        if (request.getGuardianName() != null) student.setGuardianName(request.getGuardianName());
        if (request.getGuardianPhone() != null) student.setGuardianPhone(request.getGuardianPhone());
        if (request.getGuardianEmail() != null) student.setGuardianEmail(request.getGuardianEmail());
        if (request.getGuardianRelation() != null) student.setGuardianRelation(request.getGuardianRelation());
        if (request.getEmergencyContact() != null) student.setEmergencyContact(request.getEmergencyContact());
        if (request.getAddress() != null) student.setAddress(request.getAddress());
        if (request.getPhotoUrl() != null) student.setPhotoUrl(request.getPhotoUrl());

        Student updated = studentRepository.save(student);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("STUDENT")
                .action("UPDATED")
                .entityId(updated.getId())
                .entityPublicId(updated.getPublicId())
                .tenantId(updated.getCollege().getTenantId())
                .collegeId(updated.getCollege().getId())
                .departmentId(updated.getDepartment().getId())
                .sectionId(updated.getSection() != null ? updated.getSection().getId() : null)
                .studentUserId(updated.getUser() != null ? updated.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Student updated: " + updated.getFirstName() + " (" + updated.getEnrolmentNo() + ")")
                .build());
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteStudent(UUID publicId) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        student.setDeleted(true);
        studentRepository.save(student);
        log.info("Soft-deleted student record with publicId: {}", publicId);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("STUDENT")
                .action("DELETED")
                .entityId(student.getId())
                .entityPublicId(student.getPublicId())
                .tenantId(student.getCollege().getTenantId())
                .collegeId(student.getCollege().getId())
                .departmentId(student.getDepartment() != null ? student.getDepartment().getId() : null)
                .sectionId(student.getSection() != null ? student.getSection().getId() : null)
                .studentUserId(student.getUser() != null ? student.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Student removed: " + student.getFirstName() + " (" + student.getEnrolmentNo() + ")")
                .build());
    }

    @Override
    @Transactional
    public String uploadStudentPhoto(UUID publicId, MultipartFile file) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());

        String filename = "students/" + publicId + "/photo_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
        String fileUrl = storeFileInStorage(filename, file);
        student.setPhotoUrl(fileUrl);
        studentRepository.save(student);
        return fileUrl;
    }

    @Override
    @Transactional
    public StudentDocumentDto uploadDocument(UUID publicId, String documentType, MultipartFile file) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());

        String filename = "students/" + publicId + "/docs/" + documentType + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
        String fileUrl = storeFileInStorage(filename, file);

        StudentDocument doc = StudentDocument.builder()
                .student(student)
                .documentType(documentType)
                .documentName(file.getOriginalFilename())
                .fileUrl(fileUrl)
                .fileSize(file.getSize())
                .contentType(file.getContentType())
                .build();
        doc.setTenantId(student.getTenantId());

        StudentDocument saved = documentRepository.save(doc);
        return StudentDocumentDto.builder()
                .id(saved.getId())
                .publicId(saved.getPublicId())
                .studentId(student.getId())
                .documentType(saved.getDocumentType())
                .documentName(saved.getDocumentName())
                .fileUrl(saved.getFileUrl())
                .fileSize(saved.getFileSize())
                .contentType(saved.getContentType())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentDocumentDto> getStudentDocuments(UUID publicId) {
        Student student = studentRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());

        return documentRepository.findByStudentIdAndIsDeletedFalse(student.getId()).stream()
                .map(doc -> StudentDocumentDto.builder()
                        .id(doc.getId())
                        .publicId(doc.getPublicId())
                        .studentId(student.getId())
                        .documentType(doc.getDocumentType())
                        .documentName(doc.getDocumentName())
                        .fileUrl(doc.getFileUrl())
                        .fileSize(doc.getFileSize())
                        .contentType(doc.getContentType())
                        .createdAt(doc.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    public String generateEnrolmentNumber(Long collegeId, Long programId) {
        int currentYear = Year.now().getValue();
        long sequenceValue = studentRepository.nextEnrolmentSequenceValue();
        return String.format("ENR-%d-C%02d-P%02d-%04d", currentYear, collegeId, programId, sequenceValue);
    }

    private String storeFileInStorage(String objectName, MultipartFile file) {
        return fileStorageService.store(objectName, file);
    }

    private StudentDto mapToDto(Student student) {
        String fullName = student.getFirstName();
        if (student.getLastName() != null && !student.getLastName().isBlank()) {
            fullName += " " + student.getLastName();
        }

        return StudentDto.builder()
                .id(student.getId())
                .publicId(student.getPublicId())
                .collegeId(student.getCollege().getId())
                .collegeName(student.getCollege().getName())
                .departmentId(student.getDepartment() != null ? student.getDepartment().getId() : (student.getProgram() != null && student.getProgram().getDepartment() != null ? student.getProgram().getDepartment().getId() : null))
                .departmentCode(student.getDepartment() != null ? student.getDepartment().getCode() : (student.getProgram() != null && student.getProgram().getDepartment() != null ? student.getProgram().getDepartment().getCode() : null))
                .departmentName(student.getDepartment() != null ? student.getDepartment().getName() : (student.getProgram() != null && student.getProgram().getDepartment() != null ? student.getProgram().getDepartment().getName() : null))
                .userId(student.getUser() != null ? student.getUser().getId() : null)
                .enrolmentNo(student.getEnrolmentNo())
                .rollNumber(student.getRollNumber())
                .firstName(student.getFirstName())
                .lastName(student.getLastName())
                .fullName(fullName)
                .email(student.getEmail())
                .phoneNumber(student.getPhoneNumber())
                .dob(student.getDob())
                .gender(student.getGender())
                .bloodGroup(student.getBloodGroup())
                .admissionDate(student.getAdmissionDate())
                .programId(student.getProgram().getId())
                .programCode(student.getProgram().getCode())
                .programName(student.getProgram().getName())
                .branchId(student.getBranch() != null ? student.getBranch().getId() : null)
                .branchName(student.getBranch() != null ? student.getBranch().getName() : null)
                .currentSemester(student.getCurrentSemester())
                .sectionId(student.getSection() != null ? student.getSection().getId() : null)
                .sectionName(student.getSection() != null ? student.getSection().getName() : null)
                .academicYearId(student.getAcademicYear() != null ? student.getAcademicYear().getId() : null)
                .academicYearName(student.getAcademicYear() != null ? student.getAcademicYear().getYearName() : null)
                .category(student.getCategory())
                .status(student.getStatus())
                .guardianName(student.getGuardianName())
                .guardianPhone(student.getGuardianPhone())
                .guardianEmail(student.getGuardianEmail())
                .guardianRelation(student.getGuardianRelation())
                .emergencyContact(student.getEmergencyContact())
                .address(student.getAddress())
                .photoUrl(student.getPhotoUrl())
                .createdAt(student.getCreatedAt())
                .updatedAt(student.getUpdatedAt())
                .build();
    }
}
