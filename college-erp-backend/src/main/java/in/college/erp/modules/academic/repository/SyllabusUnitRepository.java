package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.SyllabusUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SyllabusUnitRepository extends JpaRepository<SyllabusUnit, Long> {

    Optional<SyllabusUnit> findByPublicIdAndIsDeletedFalse(UUID publicId);

    List<SyllabusUnit> findByCourseIdAndIsDeletedFalseOrderByUnitNumberAsc(Long courseId);
}
