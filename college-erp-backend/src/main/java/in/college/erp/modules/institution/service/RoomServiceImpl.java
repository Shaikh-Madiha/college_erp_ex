package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.institution.dto.RoomDto;
import in.college.erp.modules.institution.dto.RoomRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Room;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final CollegeRepository collegeRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<RoomDto> getRoomsByCollege(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        return roomRepository.findByCollegeIdAndIsDeletedFalse(collegeId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomDto getRoomByPublicId(UUID publicId) {
        Room room = roomRepository.findByPublicId(publicId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(room.getCollege().getId());
        return mapToDto(room);
    }

    @Override
    @Transactional
    public RoomDto createRoom(RoomRequest request) {
        isolationService.validateCurrentUserAccessToCollege(request.getCollegeId());
        College college = collegeRepository.findById(request.getCollegeId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));

        Room room = Room.builder()
                .college(college)
                .roomNumber(request.getRoomNumber().trim().toUpperCase())
                .building(request.getBuilding())
                .capacity(request.getCapacity() > 0 ? request.getCapacity() : 60)
                .roomType(request.getRoomType() != null ? request.getRoomType() : "CLASSROOM")
                .build();
        room.setTenantId(college.getTenantId());

        Room saved = roomRepository.save(room);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public void deleteRoom(UUID publicId) {
        Room room = roomRepository.findByPublicId(publicId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(room.getCollege().getId());

        room.setDeleted(true);
        roomRepository.save(room);
    }

    private RoomDto mapToDto(Room room) {
        return RoomDto.builder()
                .id(room.getId())
                .publicId(room.getPublicId())
                .collegeId(room.getCollege().getId())
                .collegeCode(room.getCollege().getCode())
                .roomNumber(room.getRoomNumber())
                .building(room.getBuilding())
                .capacity(room.getCapacity())
                .roomType(room.getRoomType())
                .createdAt(room.getCreatedAt())
                .build();
    }
}
