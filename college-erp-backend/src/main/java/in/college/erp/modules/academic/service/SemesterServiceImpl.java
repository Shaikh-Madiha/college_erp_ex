package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SemesterDto;
import in.college.erp.modules.academic.dto.SemesterRequest;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SemesterRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SemesterServiceImpl implements SemesterService {

    private final SemesterRepository semesterRepository;
    private final ProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<SemesterDto> getSemestersByProgram(Long programId) {
        Program program = programRepository.findById(programId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", programId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
        return semesterRepository.findByProgramIdAndIsDeletedFalse(programId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SemesterDto> getSemestersByProgram(Long programId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Program program = programRepository.findById(programId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", programId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Semester> semesterPage = semesterRepository.findByProgramIdAndIsDeletedFalse(programId, pageable);
        return PagedResponse.of(semesterPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SemesterDto> getSemestersByCollege(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        return semesterRepository.findByCollegeId(collegeId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SemesterDto> getSemestersByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Semester> semesterPage = semesterRepository.findByCollegeId(collegeId, pageable);
        return PagedResponse.of(semesterPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public SemesterDto getSemesterByPublicId(UUID publicId) {
        Semester semester = semesterRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());
        return mapToDto(semester);
    }

    @Override
    @Transactional(readOnly = true)
    public SemesterDto getSemesterById(Long id) {
        Semester semester = semesterRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "id", id));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());
        return mapToDto(semester);
    }

    @Override
    @Transactional
    public SemesterDto createSemester(SemesterRequest request) {
        Program program = programRepository.findById(request.getProgramId())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", request.getProgramId()));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());

        AcademicYear academicYear = academicYearRepository.findById(request.getAcademicYearId())
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", request.getAcademicYearId()));
        validateProgramAndAcademicYearRelationship(program, academicYear);

        if (semesterRepository.findByProgramIdAndAcademicYearIdAndSemesterNumber(
                request.getProgramId(), request.getAcademicYearId(), request.getSemesterNumber()).isPresent()) {
            throw new IllegalArgumentException("Semester " + request.getSemesterNumber() + " already exists for this program and academic year");
        }

        Semester semester = Semester.builder()
                .program(program)
                .academicYear(academicYear)
                .semesterNumber(request.getSemesterNumber())
                .termType(request.getTermType().trim().toUpperCase())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        semester.setTenantId(program.getTenantId());

        Semester saved = semesterRepository.save(semester);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public SemesterDto updateSemester(UUID publicId, SemesterRequest request) {
        Semester semester = semesterRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());

        Program requestedProgram = programRepository.findById(request.getProgramId())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", request.getProgramId()));
        AcademicYear requestedAcademicYear = academicYearRepository.findById(request.getAcademicYearId())
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", request.getAcademicYearId()));
        isolationService.validateCurrentUserAccessToCollege(requestedProgram.getDepartment().getCollege().getId());
        validateProgramAndAcademicYearRelationship(requestedProgram, requestedAcademicYear);

        if (request.getSemesterNumber() != semester.getSemesterNumber() ||
                !request.getProgramId().equals(semester.getProgram().getId()) ||
                !request.getAcademicYearId().equals(semester.getAcademicYear().getId())) {
            if (semesterRepository.findByProgramIdAndAcademicYearIdAndSemesterNumber(
                    request.getProgramId(), request.getAcademicYearId(), request.getSemesterNumber()).isPresent()) {
                throw new IllegalArgumentException("Semester " + request.getSemesterNumber() + " already exists for this program and academic year");
            }
        }

        if (!request.getProgramId().equals(semester.getProgram().getId())) {
            Program program = programRepository.findById(request.getProgramId())
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Program", "id", request.getProgramId()));
            isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
            semester.setProgram(program);
        }

        if (!request.getAcademicYearId().equals(semester.getAcademicYear().getId())) {
            AcademicYear academicYear = academicYearRepository.findById(request.getAcademicYearId())
                    .filter(a -> !a.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", request.getAcademicYearId()));
            semester.setAcademicYear(academicYear);
        }

        semester.setSemesterNumber(request.getSemesterNumber());
        semester.setTermType(request.getTermType().trim().toUpperCase());
        semester.setStartDate(request.getStartDate());
        semester.setEndDate(request.getEndDate());

        Semester updated = semesterRepository.save(semester);
        return mapToDto(updated);
    }

    private void validateProgramAndAcademicYearRelationship(Program program, AcademicYear academicYear) {
        Long programCollegeId = program.getDepartment().getCollege().getId();
        if (academicYear.getCollege() == null || !programCollegeId.equals(academicYear.getCollege().getId())) {
            throw new IllegalArgumentException("Program and academic year must belong to the same institution");
        }
        isolationService.validateCurrentUserAccessToCollege(academicYear.getCollege().getId());
    }

    @Override
    @Transactional
    public void deleteSemester(UUID publicId) {
        Semester semester = semesterRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());

        semester.setDeleted(true);
        semesterRepository.save(semester);
    }

    private SemesterDto mapToDto(Semester semester) {
        return SemesterDto.builder()
                .id(semester.getId())
                .publicId(semester.getPublicId())
                .programId(semester.getProgram().getId())
                .programCode(semester.getProgram().getCode())
                .programName(semester.getProgram().getName())
                .academicYearId(semester.getAcademicYear().getId())
                .academicYearName(semester.getAcademicYear().getYearName())
                .semesterNumber(semester.getSemesterNumber())
                .termType(semester.getTermType())
                .startDate(semester.getStartDate())
                .endDate(semester.getEndDate())
                .createdAt(semester.getCreatedAt())
                .build();
    }
}
