package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.exception.DuplicateFavoriteException;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class FavoriteEventServiceTest {

    private FavoriteEventRepository repository;
    private FavoriteEventService service;

    @BeforeEach
    void setUp() {
        repository = mock(FavoriteEventRepository.class);
        service = new FavoriteEventService(repository);
    }

    @Test
    void createSavesANewFavorite() {
        when(repository.existsByExternalEventId("evt-1")).thenReturn(false);
        when(repository.save(any(FavoriteEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        SaveFavoriteRequest request = new SaveFavoriteRequest(
                "evt-1", "Jazz Night", "2026-05-01T18:00:00Z", "2026-05-01T22:00:00Z",
                "Blue Note", "Warszawa", "music-jazz", "Jazz", "https://img", 52.2, 21.0,
                false, "PLN", 5000L, "Looks fun");

        FavoriteEvent saved = service.create(request);

        assertThat(saved.getExternalEventId()).isEqualTo("evt-1");
        assertThat(saved.getName()).isEqualTo("Jazz Night");
        ArgumentCaptor<FavoriteEvent> captor = ArgumentCaptor.forClass(FavoriteEvent.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getNotes()).isEqualTo("Looks fun");
    }

    @Test
    void createRejectsADuplicateExternalEventId() {
        when(repository.existsByExternalEventId("evt-1")).thenReturn(true);

        SaveFavoriteRequest request = new SaveFavoriteRequest(
                "evt-1", "Jazz Night", null, null, null, null, null, null, null, null, null,
                null, null, null, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(DuplicateFavoriteException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateNotesChangesOnlyTheNotesField() {
        FavoriteEvent existing = new FavoriteEvent("evt-2", "Food Fair", null, null, null, null,
                null, null, null, null, null, null, null, null, "old note");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(any(FavoriteEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        FavoriteEvent updated = service.updateNotes(7L, "new note");

        assertThat(updated.getNotes()).isEqualTo("new note");
        assertThat(updated.getName()).isEqualTo("Food Fair");
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    void findAllReturnsEveryStoredFavorite() {
        when(repository.findAll()).thenReturn(List.of(
                new FavoriteEvent("e1", "A", null, null, null, null, null, null, null, null, null, null, null, null, null),
                new FavoriteEvent("e2", "B", null, null, null, null, null, null, null, null, null, null, null, null, null)
        ));

        assertThat(service.findAll()).hasSize(2);
    }
}
