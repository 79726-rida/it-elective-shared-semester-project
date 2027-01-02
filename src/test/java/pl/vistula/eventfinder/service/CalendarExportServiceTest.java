package pl.vistula.eventfinder.service;

import org.junit.jupiter.api.Test;
import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalendarExportServiceTest {

    private static final Instant START = Instant.parse("2027-01-15T18:00:00Z");

    private final CalendarExportService service = new CalendarExportService();

    @Test
    void writesDatesPlaceAndNote() {
        String calendar = service.toCalendar(
                event("Jazz Night", START, START.plusSeconds(7200), "Klub Stodoła", "Bring tickets"));

        assertThat(calendar).startsWith("BEGIN:VCALENDAR\r\n").endsWith("END:VCALENDAR\r\n")
                .contains("UID:event-1@eventfinder\r\n")
                .contains("DTSTART:20270115T180000Z\r\n")
                .contains("DTEND:20270115T200000Z\r\n")
                .contains("SUMMARY:Jazz Night\r\n")
                .contains("LOCATION:Klub Stodoła\\, Warszawa\r\n")
                .contains("DESCRIPTION:Bring tickets\r\n");
    }

    @Test
    void escapesSpecialCharactersSoTextCannotAddLines() {
        String calendar = service.toCalendar(event("Rock; Pop\\Jazz", START, null, null, "one\r\nEND:VEVENT"));

        assertThat(calendar).contains("SUMMARY:Rock\\; Pop\\\\Jazz\r\n")
                .contains("DESCRIPTION:one\\nEND:VEVENT\r\n");
    }

    @Test
    void leavesOutMissingFieldsAndAnEndBeforeTheStart() {
        String calendar = service.toCalendar(event("Jazz", START, START.minusSeconds(60), null, " "));

        assertThat(calendar).doesNotContain("DTEND").doesNotContain("DESCRIPTION");
    }

    @Test
    void foldsLongLinesWithoutBreakingPolishLetters() {
        String name = "Żółć ".repeat(40).trim();

        String calendar = service.toCalendar(event(name, START, null, null, null));

        assertThat(calendar.split("\r\n"))
                .allSatisfy(line -> assertThat(line.getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(75));
        assertThat(calendar.replace("\r\n ", "")).contains("SUMMARY:" + name + "\r\n");
    }

    @Test
    void rejectsAnEventWithoutADate() {
        FavoriteEvent undated = event("Mystery", null, null, null, null);

        assertThatThrownBy(() -> service.toCalendar(undated)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static FavoriteEvent event(String name, Instant startsAt, Instant endsAt, String venue, String notes) {
        return new FavoriteEvent(null, "event-1", name, startsAt, endsAt, venue, "Warszawa",
                null, null, null, null, null, null, null, null, notes);
    }
}
