package com.coradio.notification.infrastructure.out.scrobble.lastfm;

import com.coradio.notification.domain.enums.ScrobbleResult;
import com.coradio.notification.domain.enums.ScrobblerProvider;
import com.coradio.notification.domain.model.ScrobbleTrack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LastFmScrobbleProviderTest {

    @Mock
    private LastFmClient client;

    @Mock
    private LastFmProperties properties;

    @InjectMocks
    private LastFmScrobbleProvider provider;

    @Test
    void shouldReturnLastFmProvider() {
        // when
        ScrobblerProvider result = provider.provider();

        // then
        assertThat(result).isEqualTo(ScrobblerProvider.LASTFM);
    }

    @Test
    void shouldReturnEnabledStatus() {
        // given
        when(properties.enabled()).thenReturn(true);

        // when
        boolean result = provider.enabled();

        // then
        assertThat(result).isTrue();

        verify(properties).enabled();
    }

    @Test
    void shouldReturnNowPlayingSupportStatus() {
        // given
        when(properties.supportsNowPlaying()).thenReturn(true);

        // when
        boolean result = provider.supportsNowPlaying();

        // then
        assertThat(result).isTrue();

        verify(properties).supportsNowPlaying();
    }

    @Test
    void shouldDelegateScrobbleToClient() {
        // given
        UUID trackId = UUID.randomUUID();
        ScrobbleTrack track = new ScrobbleTrack(
                trackId,
                ScrobblerProvider.LASTFM,
                "Artist",
                "Title",
                "Album",
                500);
        long playedAt = 1730000000L;

        ScrobbleResult expectedResult = ScrobbleResult.SUCCESS;

        when(client.scrobble(track, playedAt))
                .thenReturn(expectedResult);

        // when
        ScrobbleResult result = provider.scrobble(track, playedAt);

        // then
        assertThat(result).isSameAs(expectedResult);

        verify(client).scrobble(track, playedAt);
    }

    @Test
    void shouldDelegateUpdateNowPlayingToClient() {
        // given
        UUID trackId = UUID.randomUUID();
        ScrobbleTrack track = new ScrobbleTrack(
                trackId,
                ScrobblerProvider.LASTFM,
                "Artist",
                "Title",
                "Album",
                500);

        ScrobbleResult expectedResult = ScrobbleResult.SUCCESS;

        when(client.updateNowPlaying(track))
                .thenReturn(expectedResult);

        // when
        ScrobbleResult result = provider.updateNowPlaying(track);

        // then
        assertThat(result).isSameAs(expectedResult);

        verify(client).updateNowPlaying(track);
    }
}
