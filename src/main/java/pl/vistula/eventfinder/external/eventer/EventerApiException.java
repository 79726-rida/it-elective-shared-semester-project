package pl.vistula.eventfinder.external.eventer;

/**
 * Thrown when the Eventer.im upstream API cannot be reached or returns an
 * unexpected response. Mapped to HTTP 502 by the global exception handler.
 */
public class EventerApiException extends RuntimeException {

    public EventerApiException(String message, Throwable cause) {
        super(message, cause);
    }

    public EventerApiException(String message) {
        super(message);
    }
}
