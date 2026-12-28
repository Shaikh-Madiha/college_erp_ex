package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByCollegeIdAndIsDeletedFalse(Long collegeId);
    List<FeeStructure> findByProgramIdAndIsDeletedFalse(Long programId);
    Optional<FeeStructure> findByCollegeIdAndProgramIdAndAcademicYearIdAndSemesterNumberAndIsDeletedFalse(
            Long collegeId, Long programId, Long academicYearId, Integer semesterNumber
    );
}
