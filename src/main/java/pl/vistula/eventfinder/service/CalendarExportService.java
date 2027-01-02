package pl.vistula.eventfinder.service;

import org.springframework.stereotype.Service;
import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Turns a saved event into an iCalendar (.ics, RFC 5545) file. */
@Service
public class CalendarExportService {

    private static final DateTimeFormatter UTC_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final int MAX_LINE_BYTES = 75;

    public String toCalendar(FavoriteEvent event) {
        if (event.getStartsAt() == null) {
            throw new ResourceNotFoundException("This event has no date yet, so it has no calendar entry");
        }
        StringBuilder calendar = new StringBuilder();
        addLine(calendar, "BEGIN:VCALENDAR");
        addLine(calendar, "VERSION:2.0");
        addLine(calendar, "PRODID:-//Vistula//EventFinder//EN");
        addLine(calendar, "BEGIN:VEVENT");
        addLine(calendar, "UID:" + escape(event.getExternalEventId()) + "@eventfinder");
        addLine(calendar, "DTSTAMP:" + UTC_DATE_TIME.format(Instant.now()));
        addLine(calendar, "DTSTART:" + UTC_DATE_TIME.format(event.getStartsAt()));
        if (event.getEndsAt() != null && event.getEndsAt().isAfter(event.getStartsAt())) {
            addLine(calendar, "DTEND:" + UTC_DATE_TIME.format(event.getEndsAt()));
        }
        addLine(calendar, "SUMMARY:" + escape(event.getName()));
        String location = location(event);
        if (!location.isEmpty()) {
            addLine(calendar, "LOCATION:" + escape(location));
        }
        if (event.getNotes() != null && !event.getNotes().isBlank()) {
            addLine(calendar, "DESCRIPTION:" + escape(event.getNotes()));
        }
        addLine(calendar, "END:VEVENT");
        addLine(calendar, "END:VCALENDAR");
        return calendar.toString();
    }

    private static String location(FavoriteEvent event) {
        return Stream.of(event.getVenueName(), event.getCity())
                .filter(Objects::nonNull)
                .filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
    }

    /** Commas, semicolons, backslashes and line breaks have a special meaning in iCalendar text. */
    private static String escape(String text) {
        return text.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\r", "\\n")
                .replace("\n", "\\n");
    }

    /** A line may have at most 75 bytes; a longer one continues on the next line after a space. */
    private static void addLine(StringBuilder calendar, String line) {
        int bytesInLine = 0;
        for (int codePoint : line.codePoints().toArray()) {
            String character = Character.toString(codePoint);
            int size = character.getBytes(StandardCharsets.UTF_8).length;
            if (bytesInLine + size > MAX_LINE_BYTES) {
                calendar.append("\r\n ");
                bytesInLine = 1;
            }
            calendar.append(character);
            bytesInLine += size;
        }
        calendar.append("\r\n");
    }
}
