package lms.system.file.infrastructure.web;

import lms.common.kernel.ErrorResponse;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.tenant.TenantRequiredException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "lms.system.file")
public class FileExceptionHandler {

    @ExceptionHandler(FileException.class)
    ResponseEntity<ErrorResponse> handleFile(FileException ex) {
        return ResponseEntity.status(statusOf(ex.code())).body(ErrorResponse.of(ex.code().name(), ex.getMessage()));
    }

    static HttpStatus statusOf(FileErrorCode code) {
        return switch (code) {
            case FILE_EMPTY -> HttpStatus.BAD_REQUEST;
            case FILE_TOO_LARGE -> HttpStatus.PAYLOAD_TOO_LARGE;
            case FILE_TYPE_NOT_ALLOWED -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case FILE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case STORAGE_NOT_CONFIGURED, STORAGE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }

    @ExceptionHandler(TenantRequiredException.class)
    ResponseEntity<ErrorResponse> handleTenantRequired(TenantRequiredException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of("TENANT_REQUIRED", "Token không thuộc tenant nào"));
    }
}
