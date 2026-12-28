package in.college.erp.modules.notice.repository;

import in.college.erp.modules.notice.entity.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NoticeRepository extends JpaRepository<Notice, Long> {

    Optional<Notice> findByPublicIdAndIsDeletedFalse(UUID publicId);

    boolean existsByCollegeIdAndTitleAndPublishedAtAfterAndIsDeletedFalse(
            Long collegeId,
            String title,
            Instant publishedAfter
    );

    @Query("SELECT n FROM Notice n WHERE n.isDeleted = false " +
            "AND (:collegeId IS NULL OR n.college.id = :collegeId) " +
            "AND (:category IS NULL OR n.category = :category) " +
            "AND (:targetRole IS NULL OR n.targetRole = 'ALL' OR n.targetRole = :targetRole) " +
            "AND (n.expiresAt IS NULL OR n.expiresAt > :now) " +
            "ORDER BY n.isPinned DESC, n.publishedAt DESC")
    Page<Notice> findActiveNotices(
            @Param("collegeId") Long collegeId,
            @Param("category") String category,
            @Param("targetRole") String targetRole,
            @Param("now") Instant now,
            Pageable pageable
    );
}
