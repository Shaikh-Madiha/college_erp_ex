package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SectionDto;
import in.college.erp.modules.academic.dto.SectionRequest;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.SectionRepository;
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
public class SectionServiceImpl implements SectionService {

    private final SectionRepository sectionRepository;
    private final SemesterRepository semesterRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<SectionDto> getSectionsBySemester(Long semesterId) {
        Semester semester = semesterRepository.findById(semesterId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "id", semesterId));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());
        return sectionRepository.findBySemesterIdAndIsDeletedFalse(semesterId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SectionDto> getSectionsBySemester(Long semesterId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Semester semester = semesterRepository.findById(semesterId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "id", semesterId));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Section> sectionPage = sectionRepository.findBySemesterIdAndIsDeletedFalse(semesterId, pageable);
        return PagedResponse.of(sectionPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SectionDto> getSectionsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Section> sectionPage = sectionRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId, pageable);
        return PagedResponse.of(sectionPage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public SectionDto getSectionByPublicId(UUID publicId) {
        Section section = sectionRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Section", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(section.getSemester().getProgram().getDepartment().getCollege().getId());
        return mapToDto(section);
    }

    @Override
    @Transactional(readOnly = true)
    public SectionDto getSectionById(Long id) {
        Section section = sectionRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Section", "id", id));
        isolationService.validateCurrentUserAccessToCollege(section.getSemester().getProgram().getDepartment().getCollege().getId());
        return mapToDto(section);
    }

    @Override
    @Transactional
    public SectionDto createSection(SectionRequest request) {
        Semester semester = semesterRepository.findById(request.getSemesterId())
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Semester", "id", request.getSemesterId()));
        isolationService.validateCurrentUserAccessToCollege(semester.getProgram().getDepartment().getCollege().getId());

        if (sectionRepository.findBySemesterIdAndName(request.getSemesterId(), request.getName().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Section with name '" + request.getName() + "' already exists in this semester");
        }

        Section section = Section.builder()
                .semester(semester)
                .name(request.getName().trim().toUpperCase())
                .capacity(request.getCapacity() > 0 ? request.getCapacity() : 60)
                .build();
        section.setTenantId(semester.getTenantId());

        Section saved = sectionRepository.save(section);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public SectionDto updateSection(UUID publicId, SectionRequest request) {
        Section section = sectionRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Section", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(section.getSemester().getProgram().getDepartment().getCollege().getId());

        if (!section.getName().equalsIgnoreCase(request.getName().trim()) &&
                sectionRepository.findBySemesterIdAndName(section.getSemester().getId(), request.getName().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Section with name '" + request.getName() + "' already exists in this semester");
        }

        section.setName(request.getName().trim().toUpperCase());
        section.setCapacity(request.getCapacity() > 0 ? request.getCapacity() : 60);

        Section updated = sectionRepository.save(section);
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteSection(UUID publicId) {
        Section section = sectionRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Section", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(section.getSemester().getProgram().getDepartment().getCollege().getId());

        section.setDeleted(true);
        sectionRepository.save(section);
    }

    private SectionDto mapToDto(Section section) {
        return SectionDto.builder()
                .id(section.getId())
                .publicId(section.getPublicId())
                .semesterId(section.getSemester().getId())
                .semesterNumber(section.getSemester().getSemesterNumber())
                .programCode(section.getSemester().getProgram().getCode())
                .name(section.getName())
                .capacity(section.getCapacity())
                .createdAt(section.getCreatedAt())
                .build();
    }
}
