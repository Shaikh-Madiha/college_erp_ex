package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.ProgramDto;
import in.college.erp.modules.academic.dto.ProgramRequest;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.DepartmentRepository;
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
public class ProgramServiceImpl implements ProgramService {

    private final ProgramRepository programRepository;
    private final DepartmentRepository departmentRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<ProgramDto> getProgramsByDepartment(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        return programRepository.findByDepartmentIdAndIsDeletedFalse(departmentId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProgramDto> getProgramsByDepartment(Long departmentId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Department department = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Program> programPage = programRepository.findByDepartmentIdAndIsDeletedFalse(departmentId, pageable);
        return PagedResponse.of(programPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProgramDto> getProgramsByCollege(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        return programRepository.findByCollegeId(collegeId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProgramDto> getProgramsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Program> programPage = programRepository.findByCollegeId(collegeId, pageable);
        return PagedResponse.of(programPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramDto getProgramByPublicId(UUID publicId) {
        Program program = programRepository.findByPublicId(publicId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
        return mapToDto(program);
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramDto getProgramById(Long id) {
        Program program = programRepository.findById(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", id));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
        return mapToDto(program);
    }

    @Override
    @Transactional
    public ProgramDto createProgram(ProgramRequest request) {
        Department department = departmentRepository.findById(request.getDepartmentId())
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());

        if (programRepository.findByDepartmentIdAndCode(request.getDepartmentId(), request.getCode().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Program code '" + request.getCode() + "' already exists in this department");
        }

        Program program = Program.builder()
                .department(department)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .degreeType(request.getDegreeType().trim().toUpperCase())
                .durationYears(request.getDurationYears())
                .totalSemesters(request.getTotalSemesters())
                .build();
        program.setTenantId(department.getTenantId());

        Program saved = programRepository.save(program);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public ProgramDto updateProgram(UUID publicId, ProgramRequest request) {
        Program program = programRepository.findByPublicId(publicId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());

        if (!program.getCode().equalsIgnoreCase(request.getCode().trim()) &&
                programRepository.findByDepartmentIdAndCode(program.getDepartment().getId(), request.getCode().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Program code '" + request.getCode() + "' already exists in this department");
        }

        program.setCode(request.getCode().trim().toUpperCase());
        program.setName(request.getName().trim());
        program.setDegreeType(request.getDegreeType().trim().toUpperCase());
        program.setDurationYears(request.getDurationYears());
        program.setTotalSemesters(request.getTotalSemesters());

        Program updated = programRepository.save(program);
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteProgram(UUID publicId) {
        Program program = programRepository.findByPublicId(publicId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());

        program.setDeleted(true);
        programRepository.save(program);
    }

    private ProgramDto mapToDto(Program program) {
        return ProgramDto.builder()
                .id(program.getId())
                .publicId(program.getPublicId())
                .departmentId(program.getDepartment().getId())
                .departmentCode(program.getDepartment().getCode())
                .departmentName(program.getDepartment().getName())
                .code(program.getCode())
                .name(program.getName())
                .degreeType(program.getDegreeType())
                .durationYears(program.getDurationYears())
                .totalSemesters(program.getTotalSemesters())
                .createdAt(program.getCreatedAt())
                .build();
    }
}
