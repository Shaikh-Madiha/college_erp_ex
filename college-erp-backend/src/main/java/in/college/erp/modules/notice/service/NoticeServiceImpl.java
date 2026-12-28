package in.college.erp.modules.notice.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.notice.dto.NoticeDto;
import in.college.erp.modules.notice.dto.NoticeRequest;
import in.college.erp.modules.notice.entity.Notice;
import in.college.erp.modules.notice.repository.NoticeRepository;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private final NoticeRepository noticeRepository;
    private final CollegeRepository collegeRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<NoticeDto> getNotices(Long collegeId, String category, String targetRole, int page, int size) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        String catFilter = StringUtils.hasText(category) ? category.trim().toUpperCase() : null;
        String roleFilter = StringUtils.hasText(targetRole) ? targetRole.trim().toUpperCase() : null;

        Page<Notice> notices = noticeRepository.findActiveNotices(
                effectiveCollegeId,
                catFilter,
                roleFilter,
                Instant.now(),
                PageRequest.of(page, size)
        );
        return PagedResponse.of(notices.map(this::toDto));
    }

    @Override
    @Transactional
    public NoticeDto createNotice(NoticeRequest request) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findByIdAndIsDeletedFalse(effectiveCollegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", effectiveCollegeId));

        Notice notice = Notice.builder()
                .college(college)
                .title(request.getTitle().trim())
                .content(request.getContent().trim())
                .category(StringUtils.hasText(request.getCategory()) ? request.getCategory().trim().toUpperCase() : "GENERAL")
                .targetRole(StringUtils.hasText(request.getTargetRole()) ? request.getTargetRole().trim().toUpperCase() : "ALL")
                .isPinned(request.isPinned())
                .publishedAt(Instant.now())
                .expiresAt(request.getExpiresAt())
                .createdByUserId(currentUserId())
                .build();
        notice.setTenantId(college.getTenantId());

        Notice saved = noticeRepository.save(notice);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("NOTICE")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Notice posted: " + saved.getTitle())
                .build());
        return toDto(saved);
    }

    @Override
    @Transactional
    public NoticeDto updateNotice(UUID publicId, NoticeRequest request) {
        Notice notice = noticeRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(notice.getCollege().getId());

        notice.setTitle(request.getTitle().trim());
        notice.setContent(request.getContent().trim());
        if (StringUtils.hasText(request.getCategory())) {
            notice.setCategory(request.getCategory().trim().toUpperCase());
        }
        if (StringUtils.hasText(request.getTargetRole())) {
            notice.setTargetRole(request.getTargetRole().trim().toUpperCase());
        }
        notice.setPinned(request.isPinned());
        notice.setExpiresAt(request.getExpiresAt());
        Notice saved = noticeRepository.save(notice);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("NOTICE")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getCollege().getTenantId())
                .collegeId(saved.getCollege().getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Notice updated: " + saved.getTitle())
                .build());
        return toDto(saved);
    }

    @Override
    @Transactional
    public NoticeDto togglePin(UUID publicId) {
        Notice notice = noticeRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(notice.getCollege().getId());
        notice.setPinned(!notice.isPinned());
        Notice saved = noticeRepository.save(notice);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("NOTICE")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getCollege().getTenantId())
                .collegeId(saved.getCollege().getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Notice pin updated: " + saved.getTitle())
                .build());
        return toDto(saved);
    }

    @Override
    @Transactional
    public void deleteNotice(UUID publicId) {
        Notice notice = noticeRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(notice.getCollege().getId());
        notice.setDeleted(true);
        noticeRepository.save(notice);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("NOTICE")
                .action("DELETED")
                .entityId(notice.getId())
                .entityPublicId(notice.getPublicId())
                .tenantId(notice.getCollege().getTenantId())
                .collegeId(notice.getCollege().getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Notice removed: " + notice.getTitle())
                .build());
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails user) {
            return user.getId();
        }
        return null;
    }

    private NoticeDto toDto(Notice notice) {
        return NoticeDto.builder()
                .id(notice.getId())
                .publicId(notice.getPublicId())
                .collegeId(notice.getCollege().getId())
                .collegeName(notice.getCollege().getName())
                .title(notice.getTitle())
                .content(notice.getContent())
                .category(notice.getCategory())
                .targetRole(notice.getTargetRole())
                .pinned(notice.isPinned())
                .publishedAt(notice.getPublishedAt())
                .expiresAt(notice.getExpiresAt())
                .createdBy(notice.getCreatedBy())
                .createdAt(notice.getCreatedAt())
                .build();
    }
}
