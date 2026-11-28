package com.coradio.notification.application.service;

import com.coradio.notification.domain.enums.ScrobbleResult;
import com.coradio.notification.domain.enums.ScrobblerProvider;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderPort;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderRegistryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessScrobbleEventServiceTest {

    @Mock
    private ScrobbleProviderRegistryPort registry;

    @Mock
    private ScrobbleProviderPort provider;

    @InjectMocks
    private ProcessScrobbleEventService service;

    @Test
    void shouldSkipExpiredEvent() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        long expiresAt = 0L;

        // when
        boolean result = service.scrobble(eventId, track, expiresAt);

        // then
        assertThat(result).isTrue();

        verifyNoInteractions(registry, provider);
    }

    @Test
    void shouldProcessEventWithoutExpiration() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(false);

        // when
        boolean result = service.scrobble(eventId, track, -1L);

        // then
        assertThat(result).isTrue();

        verify(registry).get(ScrobblerProvider.LASTFM);
        verify(provider).enabled();
        verify(provider, never()).scrobble(any(), anyLong());
    }

    @Test
    void shouldReturnFalseWhenProviderNotFound() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(null);

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isFalse();

        verify(registry).get(ScrobblerProvider.LASTFM);
        verifyNoInteractions(provider);
    }

    @Test
    void shouldSkipUpdateWhenProviderIsDisabled() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(false);

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isTrue();

        verify(provider).enabled();
        verify(provider, never()).scrobble(any(), anyLong());
    }

    @Test
    void shouldSkipUpdateWhenProviderDoesNotSupportScrobble() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isTrue();

        verify(provider).enabled();
        verify(provider, never()).scrobble(any(), anyLong());
    }

    @Test
    void shouldUpdateScrobbleSuccessfully() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.scrobble(track, playedAt))
                .thenReturn(ScrobbleResult.FAILURE);

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isTrue();

        verify(provider).scrobble(track, playedAt);
    }

    @Test
    void shouldReturnTrueWhenUpdateScrobbleTimesOut() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.scrobble(track, playedAt))
                .thenReturn(ScrobbleResult.TIMEOUT);

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isTrue();

        verify(provider).scrobble(track, playedAt);
    }

    @Test
    void shouldReturnFalseWhenProviderThrowsException() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();
        long playedAt = Instant.now().getEpochSecond();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.scrobble(track, playedAt))
                .thenThrow(new RuntimeException("Provider unavailable"));

        // when
        boolean result = service.scrobble(eventId, track, playedAt);

        // then
        assertThat(result).isFalse();

        verify(provider).scrobble(track, playedAt);
    }

    private ScrobbleTrack createTrack() {
        return new ScrobbleTrack(
                UUID.randomUUID(),
                ScrobblerProvider.LASTFM,
                "Artist",
                "Title",
                "Album",
                500);
    }

}