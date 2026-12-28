package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByCollegeIdAndIsDeletedFalse(Long collegeId);

    List<Room> findByCollegeTenantTenantIdAndIsDeletedFalse(String tenantId);

    Optional<Room> findByCollegeIdAndRoomNumber(Long collegeId, String roomNumber);

    Optional<Room> findByPublicId(UUID publicId);
}
