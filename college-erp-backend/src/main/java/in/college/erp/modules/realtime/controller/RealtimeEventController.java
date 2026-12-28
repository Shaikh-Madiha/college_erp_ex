package in.college.erp.modules.realtime.controller;

import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Tag(name = "Real-Time Events", description = "Scoped Server-Sent Events stream for live UI updates across modules.")
@SecurityRequirement(name = "BearerAuth")
public class RealtimeEventController {

    private final RealtimeEventService realtimeEventService;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Subscribe to live ERP events", description = "Streams scoped change events for the authenticated user's role, college, department, or personal records.")
    public SseEmitter stream(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return realtimeEventService.subscribe(userDetails.getId());
    }
}
