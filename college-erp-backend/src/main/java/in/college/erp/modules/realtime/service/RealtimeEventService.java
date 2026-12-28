package in.college.erp.modules.realtime.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.academic.entity.AdminDepartment;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.academic.repository.FacultyCourseAllocationRepository;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RealtimeEventService implements MessageListener {

    public static final String CHANNEL_NAME = "erp:realtime:events";
    private static final long SSE_TIMEOUT_MS = 30L * 60L * 1000L; // 30 minutes

    private final CopyOnWriteArrayList<ClientSubscription> subscriptions = new CopyOnWriteArrayList<>();

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final AdminDepartmentRepository adminDepartmentRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final FacultyCourseAllocationRepository allocationRepository;

    public SseEmitter subscribe(Long userId) {
        User user = userRepository.findByIdWithRolesAndPermissions(userId).orElse(null);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        if (user == null || user.isDeleted()) {
            emitter.complete();
            return emitter;
        }

        Set<String> roles = user.getRoles() != null
                ? user.getRoles().stream().map(Role::getName).collect(Collectors.toSet())
                : Set.of();

        Long collegeId = user.getCollege() != null ? user.getCollege().getId() : null;
        String tenantId = user.getCollege() != null ? user.getCollege().getTenantId() : user.getTenantId();
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;

        if (departmentId == null) {
            List<AdminDepartment> ad = adminDepartmentRepository.findByUserId(userId);
            if (!ad.isEmpty()) {
                departmentId = ad.get(0).getDepartment().getId();
            }
        }
        Long facultyId = facultyRepository.findByUserId(userId).map(f -> f.getId()).orElse(null);
        Long studentId = studentRepository.findByUserId(userId).map(s -> s.getId()).orElse(null);
        if (departmentId == null && facultyId != null) {
            departmentId = facultyRepository.findById(facultyId).map(f -> f.getDepartment().getId()).orElse(null);
        }
        if (departmentId == null && studentId != null) {
            departmentId = studentRepository.findById(studentId).map(s -> s.getDepartment().getId()).orElse(null);
        }

        Set<Long> allocatedCourseIds = Set.of();
        Set<Long> allocatedSectionIds = Set.of();
        if (facultyId != null && !roles.contains("ROLE_SUPER_ADMIN")
                && !roles.contains("ROLE_TENANT_ADMIN")
                && !roles.contains("ROLE_ADMIN")
                && !roles.contains("ROLE_DEPARTMENT_ADMIN")) {
            var allocs = allocationRepository.findByFacultyIdAndIsDeletedFalse(facultyId);
            allocatedCourseIds = allocs.stream()
                    .map(a -> a.getCourse().getId())
                    .collect(Collectors.toSet());
            allocatedSectionIds = allocs.stream()
                    .filter(a -> a.getSection() != null)
                    .map(a -> a.getSection().getId())
                    .collect(Collectors.toSet());
        }

        ClientSubscription sub = new ClientSubscription(
                userId,
                tenantId,
                collegeId,
                departmentId,
                roles,
                allocatedCourseIds,
                allocatedSectionIds,
                emitter
        );

        emitter.onCompletion(() -> subscriptions.remove(sub));
        emitter.onTimeout(() -> {
            subscriptions.remove(sub);
            emitter.complete();
        });
        emitter.onError(ex -> subscriptions.remove(sub));

        subscriptions.add(sub);

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"status\":\"connected\",\"userId\":" + userId + "}"));
        } catch (IOException e) {
            subscriptions.remove(sub);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    public void publishAfterCommit(ErpChangeEvent event) {
        if (event.getEventId() == null) {
            event.setEventId(UUID.randomUUID().toString());
        }
        if (event.getTimestamp() == null) {
            event.setTimestamp(Instant.now());
        }
        if (event.getTenantId() == null && event.getCollegeId() != null) {
            collegeRepository.findById(event.getCollegeId())
                    .ifPresent(c -> event.setTenantId(c.getTenantId()));
        }

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchEvent(event);
                }
            });
        } else {
            dispatchEvent(event);
        }
    }

    private void dispatchEvent(ErpChangeEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            redisTemplate.convertAndSend(CHANNEL_NAME, json);
        } catch (Exception e) {
            log.warn("Redis publish failed for realtime event {}, falling back to local broadcast: {}",
                    event.getEntityType(), e.getMessage());
            broadcastLocal(event);
        }
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String json = new String(message.getBody(), StandardCharsets.UTF_8);
            ErpChangeEvent event = objectMapper.readValue(json, ErpChangeEvent.class);
            broadcastLocal(event);
        } catch (Exception e) {
            log.warn("Failed to deserialize realtime event from Redis: {}", e.getMessage());
        }
    }

    private void broadcastLocal(ErpChangeEvent event) {
        if (subscriptions.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            log.warn("Failed to serialize realtime event: {}", e.getMessage());
            return;
        }

        for (ClientSubscription sub : subscriptions) {
            if (!canReceive(sub, event)) {
                continue;
            }
            try {
                sub.emitter().send(SseEmitter.event()
                        .id(event.getEventId())
                        .name("erp-change")
                        .data(json));
            } catch (Exception e) {
                subscriptions.remove(sub);
                try {
                    sub.emitter().complete();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Scheduled(fixedRate = 25000)
    public void sendHeartbeats() {
        for (ClientSubscription sub : subscriptions) {
            try {
                sub.emitter().send(SseEmitter.event().name("ping").data("ok"));
            } catch (Exception e) {
                subscriptions.remove(sub);
            }
        }
    }

    private boolean canReceive(ClientSubscription sub, ErpChangeEvent event) {
        Set<String> roles = sub.roles();

        // Tier 1: Super Admin sees everything
        if (roles.contains("ROLE_SUPER_ADMIN")) {
            return true;
        }

        // Global role/university changes are visible to Super Admin, and to others only when relevant to their scope
        if ("ROLE".equalsIgnoreCase(event.getEntityType()) && event.getCollegeId() == null) {
            return false;
        }

        // Tier 2: Tenant Admin sees everything in their tenant
        if (roles.contains("ROLE_TENANT_ADMIN")) {
            if (event.getTenantId() != null && sub.tenantId() != null) {
                return Objects.equals(sub.tenantId(), event.getTenantId());
            }
            return event.getCollegeId() != null && Objects.equals(sub.collegeId(), event.getCollegeId());
        }

        // Must belong to same college for all lower tiers
        if (event.getCollegeId() == null || !Objects.equals(sub.collegeId(), event.getCollegeId())) {
            return false;
        }

        // Tier 3: College Admin sees everything in their college
        if (roles.contains("ROLE_ADMIN")) {
            return true;
        }

        // College-wide announcements / settings / department structure updates
        boolean isCollegeWideInfo = "NOTICE".equalsIgnoreCase(event.getEntityType())
                || "SETTINGS".equalsIgnoreCase(event.getEntityType())
                || "COLLEGE".equalsIgnoreCase(event.getEntityType());
        if (isCollegeWideInfo) {
            return true;
        }

        // Tier 4: Department Admin sees everything in their single department
        if (roles.contains("ROLE_DEPARTMENT_ADMIN")) {
            if (event.getDepartmentId() == null) {
                return "DEPARTMENT".equalsIgnoreCase(event.getEntityType())
                        && Objects.equals(sub.departmentId(), event.getEntityId());
            }
            return Objects.equals(sub.departmentId(), event.getDepartmentId());
        }

        // Tier 5: Faculty sees their own changes and changes for their assigned courses/sections/department
        if (roles.contains("ROLE_FACULTY")) {
            if (event.getFacultyUserId() != null && Objects.equals(sub.userId(), event.getFacultyUserId())) {
                return true;
            }
            if ("ALLOCATION".equalsIgnoreCase(event.getEntityType())) {
                return Objects.equals(sub.userId(), event.getFacultyUserId());
            }
            if (event.getCourseId() != null && sub.allocatedCourseIds().contains(event.getCourseId())) {
                return true;
            }
            if (event.getSectionId() != null && sub.allocatedSectionIds().contains(event.getSectionId())) {
                return true;
            }
            return event.getDepartmentId() != null && Objects.equals(sub.departmentId(), event.getDepartmentId());
        }

        // Tier 6: Student sees only their own record events + exam schedules/published results in their dept
        if (roles.contains("ROLE_STUDENT")) {
            if (event.getStudentUserId() != null) {
                return Objects.equals(sub.userId(), event.getStudentUserId());
            }
            if ("EXAM".equalsIgnoreCase(event.getEntityType()) || "DEPARTMENT".equalsIgnoreCase(event.getEntityType())) {
                return event.getDepartmentId() == null || Objects.equals(sub.departmentId(), event.getDepartmentId());
            }
            return false;
        }

        return false;
    }

    private record ClientSubscription(
            Long userId,
            String tenantId,
            Long collegeId,
            Long departmentId,
            Set<String> roles,
            Set<Long> allocatedCourseIds,
            Set<Long> allocatedSectionIds,
            SseEmitter emitter
    ) {}
}
