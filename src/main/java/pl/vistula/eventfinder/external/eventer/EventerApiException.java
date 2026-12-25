package pl.vistula.eventfinder.external.eventer;

public class EventerApiException extends RuntimeException {

    public EventerApiException(String message, Throwable cause) {
        super(message, cause);
    }

    public EventerApiException(String message) {
        super(message);
    }
}
