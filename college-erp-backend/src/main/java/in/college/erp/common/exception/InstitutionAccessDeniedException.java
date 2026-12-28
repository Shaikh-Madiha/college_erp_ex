package in.college.erp.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class InstitutionAccessDeniedException extends RuntimeException {

    public InstitutionAccessDeniedException(String message) {
        super(message);
    }

    public InstitutionAccessDeniedException(Long userId, Long collegeId) {
        super("Access Denied: User ID " + userId + " is not authorized to access data for College ID " + collegeId);
    }
}
