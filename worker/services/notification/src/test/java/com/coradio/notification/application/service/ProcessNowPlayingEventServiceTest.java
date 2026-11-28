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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessNowPlayingEventServiceTest {

    @Mock
    private ScrobbleProviderRegistryPort registry;

    @Mock
    private ScrobbleProviderPort provider;

    @InjectMocks
    private ProcessNowPlayingEventService service;

    @Test
    void shouldSkipExpiredEvent() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        long expiresAt = 0L;

        // when
        boolean result = service.update(eventId, track, expiresAt);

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
        boolean result = service.update(eventId, track, -1L);

        // then
        assertThat(result).isTrue();

        verify(registry).get(ScrobblerProvider.LASTFM);
        verify(provider, times(2)).enabled();
        verify(provider, never()).updateNowPlaying(any());
    }

    @Test
    void shouldReturnFalseWhenProviderNotFound() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(null);

        // when
        boolean result = service.update(eventId, track, futureExpiration());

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

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(false);

        // when
        boolean result = service.update(eventId, track, futureExpiration());

        // then
        assertThat(result).isTrue();

        verify(provider, times(2)).enabled();
        verify(provider, never()).supportsNowPlaying();
        verify(provider, never()).updateNowPlaying(any());
    }

    @Test
    void shouldSkipUpdateWhenProviderDoesNotSupportNowPlaying() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.supportsNowPlaying()).thenReturn(false);

        // when
        boolean result = service.update(eventId, track, futureExpiration());

        // then
        assertThat(result).isTrue();

        verify(provider, times(2)).enabled();
        verify(provider).supportsNowPlaying();
        verify(provider, never()).updateNowPlaying(any());
    }

    @Test
    void shouldUpdateNowPlayingSuccessfully() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.supportsNowPlaying()).thenReturn(true);
        when(provider.updateNowPlaying(track))
                .thenReturn(ScrobbleResult.FAILURE);

        // when
        boolean result = service.update(eventId, track, futureExpiration());

        // then
        assertThat(result).isTrue();

        verify(provider).updateNowPlaying(track);
    }

    @Test
    void shouldReturnTrueWhenUpdateNowPlayingTimesOut() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.supportsNowPlaying()).thenReturn(true);
        when(provider.updateNowPlaying(track))
                .thenReturn(ScrobbleResult.TIMEOUT);

        // when
        boolean result = service.update(eventId, track, futureExpiration());

        // then
        assertThat(result).isTrue();

        verify(provider).updateNowPlaying(track);
    }

    @Test
    void shouldReturnFalseWhenProviderThrowsException() {
        // given
        UUID eventId = UUID.randomUUID();
        ScrobbleTrack track = createTrack();

        when(registry.get(ScrobblerProvider.LASTFM))
                .thenReturn(provider);
        when(provider.enabled()).thenReturn(true);
        when(provider.supportsNowPlaying()).thenReturn(true);
        when(provider.updateNowPlaying(track))
                .thenThrow(new RuntimeException("Provider unavailable"));

        // when
        boolean result = service.update(eventId, track, futureExpiration());

        // then
        assertThat(result).isFalse();

        verify(provider).updateNowPlaying(track);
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

    private long futureExpiration() {
        return Instant.now().plusSeconds(3600).getEpochSecond();
    }
}
