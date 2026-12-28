package in.college.erp.modules.academic.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SectionDto;
import in.college.erp.modules.academic.dto.SectionRequest;

import java.util.List;
import java.util.UUID;

public interface SectionService {

    List<SectionDto> getSectionsBySemester(Long semesterId);

    PagedResponse<SectionDto> getSectionsBySemester(Long semesterId, int page, int size, String sortBy, String sortDirection);

    PagedResponse<SectionDto> getSectionsByCollege(Long collegeId, int page, int size, String sortBy, String sortDirection);

    SectionDto getSectionByPublicId(UUID publicId);

    SectionDto getSectionById(Long id);

    SectionDto createSection(SectionRequest request);

    SectionDto updateSection(UUID publicId, SectionRequest request);

    void deleteSection(UUID publicId);
}
