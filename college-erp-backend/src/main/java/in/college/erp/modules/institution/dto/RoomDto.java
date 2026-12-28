package in.college.erp.modules.institution.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomDto {

    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeCode;
    private String roomNumber;
    private String building;
    private int capacity;
    private String roomType;
    private Instant createdAt;
}
