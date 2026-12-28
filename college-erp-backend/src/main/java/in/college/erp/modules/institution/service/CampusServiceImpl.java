package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.institution.dto.CampusDto;
import in.college.erp.modules.institution.dto.CampusRequest;
import in.college.erp.modules.institution.entity.Campus;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CampusRepository;
import in.college.erp.modules.institution.repository.CollegeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CampusServiceImpl implements CampusService {

    private final CampusRepository campusRepository;
    private final CollegeRepository collegeRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<CampusDto> getCampusesByCollege(Long collegeId) {
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        return campusRepository.findByCollegeIdAndIsDeletedFalse(collegeId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CampusDto getCampusByPublicId(UUID publicId) {
        Campus campus = campusRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Campus", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(campus.getCollege().getId());
        return mapToDto(campus);
    }

    @Override
    @Transactional(readOnly = true)
    public CampusDto getCampusById(Long id) {
        Campus campus = campusRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Campus", "id", id));
        isolationService.validateCurrentUserAccessToCollege(campus.getCollege().getId());
        return mapToDto(campus);
    }

    @Override
    @Transactional
    public CampusDto createCampus(CampusRequest request) {
        isolationService.validateCurrentUserAccessToCollege(request.getCollegeId());
        College college = collegeRepository.findById(request.getCollegeId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));

        Campus campus = Campus.builder()
                .college(college)
                .name(request.getName().trim())
                .location(request.getLocation())
                .build();
        campus.setTenantId(college.getTenantId());

        Campus saved = campusRepository.save(campus);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public CampusDto updateCampus(UUID publicId, CampusRequest request) {
        Campus campus = campusRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Campus", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(campus.getCollege().getId());

        if (request.getCollegeId() != null && !request.getCollegeId().equals(campus.getCollege().getId())) {
            isolationService.validateCurrentUserAccessToCollege(request.getCollegeId());
            throw new IllegalArgumentException("Cannot reassign campus to a different college");
        }

        campus.setName(request.getName().trim());
        campus.setLocation(request.getLocation());

        Campus updated = campusRepository.save(campus);
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteCampus(UUID publicId) {
        Campus campus = campusRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Campus", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(campus.getCollege().getId());

        campus.setDeleted(true);
        campusRepository.save(campus);
    }

    private CampusDto mapToDto(Campus campus) {
        return CampusDto.builder()
                .id(campus.getId())
                .publicId(campus.getPublicId())
                .collegeId(campus.getCollege().getId())
                .collegeCode(campus.getCollege().getCode())
                .name(campus.getName())
                .location(campus.getLocation())
                .createdAt(campus.getCreatedAt())
                .build();
    }
}
