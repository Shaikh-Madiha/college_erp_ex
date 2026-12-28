package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.dto.StudyMaterialDto;
import in.college.erp.modules.academic.dto.StudyMaterialRequest;
import in.college.erp.modules.academic.dto.SyllabusUnitDto;
import in.college.erp.modules.academic.dto.SyllabusUnitRequest;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.StudyMaterial;
import in.college.erp.modules.academic.entity.SyllabusUnit;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.StudyMaterialRepository;
import in.college.erp.modules.academic.repository.SyllabusUnitRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SyllabusServiceImpl implements SyllabusService {

    private final SyllabusUnitRepository unitRepository;
    private final StudyMaterialRepository materialRepository;
    private final CourseRepository courseRepository;
    private final FacultyRepository facultyRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SyllabusUnitDto> getSyllabusByCourse(Long courseId) {
        return unitRepository.findByCourseIdAndIsDeletedFalseOrderByUnitNumberAsc(courseId)
                .stream().map(this::mapUnitToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SyllabusUnitDto createSyllabusUnit(SyllabusUnitRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        SyllabusUnit unit = SyllabusUnit.builder()
                .course(course)
                .unitNumber(request.getUnitNumber())
                .title(request.getTitle())
                .description(request.getDescription())
                .hoursAllocated(request.getHoursAllocated() != null ? request.getHoursAllocated() : 10)
                .build();

        return mapUnitToDto(unitRepository.save(unit));
    }

    @Override
    @Transactional
    public SyllabusUnitDto updateSyllabusUnit(UUID publicId, SyllabusUnitRequest request) {
        SyllabusUnit unit = unitRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Syllabus unit not found"));

        unit.setUnitNumber(request.getUnitNumber());
        unit.setTitle(request.getTitle());
        unit.setDescription(request.getDescription());
        if (request.getHoursAllocated() != null) {
            unit.setHoursAllocated(request.getHoursAllocated());
        }

        return mapUnitToDto(unitRepository.save(unit));
    }

    @Override
    @Transactional
    public void deleteSyllabusUnit(UUID publicId) {
        SyllabusUnit unit = unitRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Syllabus unit not found"));
        unit.setDeleted(true);
        unitRepository.save(unit);
    }

    @Override
    @Transactional
    public StudyMaterialDto addStudyMaterial(StudyMaterialRequest request) {
        return addStudyMaterial(null, request);
    }

    @Override
    @Transactional
    public StudyMaterialDto addStudyMaterial(String unitIdentifier, StudyMaterialRequest request) {
        SyllabusUnit unit = null;
        if (unitIdentifier != null && !unitIdentifier.isBlank()) {
            try {
                UUID uuid = UUID.fromString(unitIdentifier);
                unit = unitRepository.findByPublicIdAndIsDeletedFalse(uuid).orElse(null);
            } catch (IllegalArgumentException e) {
                try {
                    Long id = Long.parseLong(unitIdentifier);
                    unit = unitRepository.findById(id).orElse(null);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (unit == null && request.getUnitId() != null) {
            unit = unitRepository.findById(request.getUnitId()).orElse(null);
        }

        if (unit == null) {
            throw new ResourceNotFoundException("Syllabus unit not found");
        }

        Faculty faculty = null;
        if (request.getUploadedByFacultyId() != null) {
            faculty = facultyRepository.findById(request.getUploadedByFacultyId()).orElse(null);
        }

        StudyMaterial material = StudyMaterial.builder()
                .unit(unit)
                .title(request.getTitle())
                .materialType(request.getMaterialType() != null ? request.getMaterialType() : "DOCUMENT")
                .fileUrl(request.getFileUrl())
                .fileSizeBytes(request.getFileSizeBytes() != null ? request.getFileSizeBytes() : 0L)
                .uploadedByFaculty(faculty)
                .build();

        return mapMaterialToDto(materialRepository.save(material));
    }

    @Override
    @Transactional
    public void deleteStudyMaterial(UUID materialPublicId) {
        StudyMaterial material = materialRepository.findByPublicIdAndIsDeletedFalse(materialPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Study material not found"));
        material.setDeleted(true);
        materialRepository.save(material);
    }

    private SyllabusUnitDto mapUnitToDto(SyllabusUnit unit) {
        List<StudyMaterialDto> materials = materialRepository.findByUnitIdAndIsDeletedFalse(unit.getId())
                .stream().map(this::mapMaterialToDto).collect(Collectors.toList());

        return SyllabusUnitDto.builder()
                .id(unit.getId())
                .publicId(unit.getPublicId())
                .courseId(unit.getCourse().getId())
                .unitNumber(unit.getUnitNumber())
                .title(unit.getTitle())
                .description(unit.getDescription())
                .hoursAllocated(unit.getHoursAllocated())
                .materials(materials)
                .build();
    }

    private StudyMaterialDto mapMaterialToDto(StudyMaterial m) {
        return StudyMaterialDto.builder()
                .id(m.getId())
                .publicId(m.getPublicId())
                .unitId(m.getUnit().getId())
                .title(m.getTitle())
                .materialType(m.getMaterialType())
                .fileUrl(m.getFileUrl())
                .fileSizeBytes(m.getFileSizeBytes())
                .uploadedByFacultyId(m.getUploadedByFaculty() != null ? m.getUploadedByFaculty().getId() : null)
                .uploadedByFacultyName(m.getUploadedByFaculty() != null ?
                        m.getUploadedByFaculty().getFirstName() + " " + (m.getUploadedByFaculty().getLastName() != null ? m.getUploadedByFaculty().getLastName() : "") : null)
                .build();
    }
}
