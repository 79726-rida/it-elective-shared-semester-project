package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.domain.AppUser;
import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.exception.DuplicateFavoriteException;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;
import pl.vistula.eventfinder.repository.AppUserRepository;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class FavoriteEventServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final AppUser OWNER = new AppUser("anna", "hash");

    private FavoriteEventRepository repository;
    private FavoriteEventService service;

    @BeforeEach
    void setUp() {
        repository = mock(FavoriteEventRepository.class);
        AppUserRepository userRepository = mock(AppUserRepository.class);
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(OWNER);
        service = new FavoriteEventService(repository, userRepository);
    }

    @Test
    void createSavesANewFavorite() {
        when(repository.existsByOwnerIdAndExternalEventId(OWNER_ID, "evt-1")).thenReturn(false);
        when(repository.save(any(FavoriteEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        SaveFavoriteRequest request = new SaveFavoriteRequest(
                "evt-1", "Jazz Night", Instant.parse("2026-05-01T18:00:00Z"), Instant.parse("2026-05-01T22:00:00Z"),
                "Blue Note", "Warszawa", "music-jazz", "Jazz", "https://img", 52.2, 21.0,
                false, "PLN", 5000L, "Looks fun");

        FavoriteEvent saved = service.create(OWNER_ID, request);

        assertThat(saved.getOwner()).isSameAs(OWNER);
        assertThat(saved.getExternalEventId()).isEqualTo("evt-1");
        assertThat(saved.getName()).isEqualTo("Jazz Night");
        ArgumentCaptor<FavoriteEvent> captor = ArgumentCaptor.forClass(FavoriteEvent.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getNotes()).isEqualTo("Looks fun");
    }

    @Test
    void createRejectsADuplicateExternalEventId() {
        when(repository.existsByOwnerIdAndExternalEventId(OWNER_ID, "evt-1")).thenReturn(true);

        SaveFavoriteRequest request = new SaveFavoriteRequest(
                "evt-1", "Jazz Night", null, null, null, null, null, null, null, null, null,
                null, null, null, null);

        assertThatThrownBy(() -> service.create(OWNER_ID, request))
                .isInstanceOf(DuplicateFavoriteException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(repository.findByIdAndOwnerId(42L, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(OWNER_ID, 42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateNotesChangesOnlyTheNotesField() {
        FavoriteEvent existing = new FavoriteEvent(OWNER, "evt-2", "Food Fair", null, null, null, null,
                null, null, null, null, null, null, null, null, "old note");
        when(repository.findByIdAndOwnerId(7L, OWNER_ID)).thenReturn(Optional.of(existing));
        when(repository.save(any(FavoriteEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        FavoriteEvent updated = service.updateNotes(OWNER_ID, 7L, "new note");

        assertThat(updated.getNotes()).isEqualTo("new note");
        assertThat(updated.getName()).isEqualTo("Food Fair");
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(repository.findByIdAndOwnerId(99L, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(OWNER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void searchNormalizesTheTextAndSortsByStartDateByDefault() {
        FavoriteEvent match = new FavoriteEvent(OWNER, "e1", "Jazz", null, null, null, null, null, null, null,
                null, null, null, null, null, null);
        when(repository.search(eq(OWNER_ID), eq("jazz"), eq(""), eq(true), any(Instant.class),
                eq(Sort.by("startsAt", "id")))).thenReturn(List.of(match));

        assertThat(service.search(OWNER_ID, "  JAZZ ", "", true, "date")).containsExactly(match);
    }
}
