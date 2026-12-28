package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.StudyMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {

    Optional<StudyMaterial> findByPublicIdAndIsDeletedFalse(UUID publicId);

    List<StudyMaterial> findByUnitIdAndIsDeletedFalse(Long unitId);
}
