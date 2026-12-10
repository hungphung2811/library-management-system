package lms.system.file.domain;

public class FileException extends RuntimeException {

    private final FileErrorCode code;

    public FileException(FileErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public FileException(FileErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public FileErrorCode code() {
        return code;
    }
}
