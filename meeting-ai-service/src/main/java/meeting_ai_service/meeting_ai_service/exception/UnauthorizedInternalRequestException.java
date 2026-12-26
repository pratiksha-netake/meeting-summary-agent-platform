package meeting_ai_service.meeting_ai_service.exception;

public class UnauthorizedInternalRequestException extends RuntimeException {

    public UnauthorizedInternalRequestException(String message) {
        super(message);
    }
}