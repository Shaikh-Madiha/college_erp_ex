package in.college.erp.modules.academic.service;

import in.college.erp.modules.academic.dto.StudyMaterialDto;
import in.college.erp.modules.academic.dto.StudyMaterialRequest;
import in.college.erp.modules.academic.dto.SyllabusUnitDto;
import in.college.erp.modules.academic.dto.SyllabusUnitRequest;

import java.util.List;
import java.util.UUID;

public interface SyllabusService {

    List<SyllabusUnitDto> getSyllabusByCourse(Long courseId);

    SyllabusUnitDto createSyllabusUnit(SyllabusUnitRequest request);

    SyllabusUnitDto updateSyllabusUnit(UUID publicId, SyllabusUnitRequest request);

    void deleteSyllabusUnit(UUID publicId);

    StudyMaterialDto addStudyMaterial(StudyMaterialRequest request);

    StudyMaterialDto addStudyMaterial(String unitIdentifier, StudyMaterialRequest request);

    void deleteStudyMaterial(UUID materialPublicId);
}
