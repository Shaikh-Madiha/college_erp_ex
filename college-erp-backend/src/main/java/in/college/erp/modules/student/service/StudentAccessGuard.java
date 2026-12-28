package in.college.erp.modules.student.service;

import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.exam.repository.StudentExamAttemptRepository;
import in.college.erp.modules.student.repository.StudentRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.exam.entity.StudentExamAttempt;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StudentAccessGuard {
    private final StudentRepository studentRepository;
    private final StudentExamAttemptRepository attemptRepository;
    private final InstitutionIsolationService isolationService;

    @Transactional(readOnly = true)
    public void assertOwnsStudentId(Long studentId) {
        CustomUserDetails user = currentUser();
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new AccessDeniedException("Student record is not accessible"));
        assertOwnershipAndInstitution(user, student);
    }

    @Transactional(readOnly = true)
    public void assertOwnsStudentPublicId(UUID studentPublicId) {
        CustomUserDetails user = currentUser();
        Student student = studentRepository.findByPublicIdAndIsDeletedFalse(studentPublicId)
                .orElseThrow(() -> new AccessDeniedException("Student record is not accessible"));
        assertOwnershipAndInstitution(user, student);
    }

    @Transactional(readOnly = true)
    public void assertOwnsExamAttempt(UUID attemptPublicId) {
        CustomUserDetails user = currentUser();
        StudentExamAttempt attempt = attemptRepository.findByPublicIdAndIsDeletedFalse(attemptPublicId)
                .orElseThrow(() -> new AccessDeniedException("Exam attempt is not accessible"));
        assertOwnershipAndInstitution(user, attempt.getStudent());
    }

    private void assertOwnershipAndInstitution(CustomUserDetails user, Student student) {
        if (user.getRoleNames().contains("ROLE_STUDENT")
                && (student.getUser() == null || !user.getId().equals(student.getUser().getId()))) {
            throw new AccessDeniedException("Students may only access their own records");
        }
        if (student.getCollege() == null) {
            throw new AccessDeniedException("Student is not associated with an institution");
        }
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
    }

    private CustomUserDetails currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user) return user;
        throw new AccessDeniedException("Unable to verify authenticated identity");
    }
}
