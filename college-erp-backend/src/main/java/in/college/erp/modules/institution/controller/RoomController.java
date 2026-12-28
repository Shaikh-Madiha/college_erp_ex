package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.institution.dto.RoomDto;
import in.college.erp.modules.institution.dto.RoomRequest;
import in.college.erp.modules.institution.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
@Tag(name = "Institution - Room & Facility Management", description = "Endpoints for managing lecture halls, laboratories, and classrooms.")
@SecurityRequirement(name = "BearerAuth")
public class RoomController {

    private final RoomService roomService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List rooms for college", description = "Retrieve list of classrooms and laboratories for a college.")
    public ResponseEntity<ApiResponse<List<RoomDto>>> getRooms(
            @RequestParam(required = false) Long collegeId
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        List<RoomDto> rooms = roomService.getRoomsByCollege(effectiveCollegeId);
        return ResponseEntity.ok(ApiResponse.ok(rooms));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get room by public UUID", description = "Retrieve single classroom/lab details.")
    public ResponseEntity<ApiResponse<RoomDto>> getRoom(@PathVariable UUID publicId) {
        RoomDto room = roomService.getRoomByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(room));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create room", description = "Provision a classroom or laboratory facility.")
    public ResponseEntity<ApiResponse<RoomDto>> createRoom(@Valid @RequestBody RoomRequest request) {
        RoomDto created = roomService.createRoom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Room created successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete room", description = "Soft delete a room facility.")
    public ResponseEntity<ApiResponse<Void>> deleteRoom(@PathVariable UUID publicId) {
        roomService.deleteRoom(publicId);
        return ResponseEntity.ok(ApiResponse.message("Room deleted successfully"));
    }
}
