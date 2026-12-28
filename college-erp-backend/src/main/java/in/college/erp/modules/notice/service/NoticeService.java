package in.college.erp.modules.notice.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.notice.dto.NoticeDto;
import in.college.erp.modules.notice.dto.NoticeRequest;

import java.util.UUID;

public interface NoticeService {

    PagedResponse<NoticeDto> getNotices(Long collegeId, String category, String targetRole, int page, int size);

    NoticeDto createNotice(NoticeRequest request);

    NoticeDto updateNotice(UUID publicId, NoticeRequest request);

    NoticeDto togglePin(UUID publicId);

    void deleteNotice(UUID publicId);
}
