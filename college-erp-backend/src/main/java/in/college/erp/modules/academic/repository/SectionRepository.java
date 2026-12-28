package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Section;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SectionRepository extends JpaRepository<Section, Long> {

    Optional<Section> findBySemesterIdAndName(Long semesterId, String name);

    Optional<Section> findByPublicId(UUID publicId);

    List<Section> findBySemesterIdAndIsDeletedFalse(Long semesterId);

    Page<Section> findBySemesterIdAndIsDeletedFalse(Long semesterId, Pageable pageable);

    @Query("SELECT s FROM Section s WHERE s.isDeleted = false AND s.semester.isDeleted = false " +
            "AND (:collegeId IS NULL OR s.semester.program.department.college.id = :collegeId)")
    Page<Section> findByCollegeIdAndIsDeletedFalse(@Param("collegeId") Long collegeId, Pageable pageable);
}
