package pl.vistula.eventfinder.dto;

import java.util.List;

public record EventSearchResultDto(List<EventSummaryDto> events, String nextCursor, long total) {
}
