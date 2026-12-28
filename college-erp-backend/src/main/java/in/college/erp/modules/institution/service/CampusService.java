package in.college.erp.modules.institution.service;

import in.college.erp.modules.institution.dto.CampusDto;
import in.college.erp.modules.institution.dto.CampusRequest;

import java.util.List;
import java.util.UUID;

public interface CampusService {

    List<CampusDto> getCampusesByCollege(Long collegeId);

    CampusDto getCampusByPublicId(UUID publicId);

    CampusDto getCampusById(Long id);

    CampusDto createCampus(CampusRequest request);

    CampusDto updateCampus(UUID publicId, CampusRequest request);

    void deleteCampus(UUID publicId);
}
