package in.college.erp.modules.institution.service;

import in.college.erp.modules.institution.dto.RoomDto;
import in.college.erp.modules.institution.dto.RoomRequest;

import java.util.List;
import java.util.UUID;

public interface RoomService {

    List<RoomDto> getRoomsByCollege(Long collegeId);

    RoomDto getRoomByPublicId(UUID publicId);

    RoomDto createRoom(RoomRequest request);

    void deleteRoom(UUID publicId);
}
