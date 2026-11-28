package com.coradio.notification.infrastructure.out.scrobble;

import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderPort;
import com.coradio.notification.domain.enums.ScrobblerProvider;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScrobbleProviderRegistryTest {

    @Mock
    private ScrobbleProviderPort lastFmProvider;

    @Mock
    private ScrobbleProviderPort libreFmProvider;

    @Test
    void shouldRegisterProviders() {
        // given
        when(lastFmProvider.provider())
                .thenReturn(ScrobblerProvider.LASTFM);
        when(libreFmProvider.provider())
                .thenReturn(ScrobblerProvider.LIBREFM);

        // when
        ScrobbleProviderRegistry registry = new ScrobbleProviderRegistry(
                List.of(lastFmProvider, libreFmProvider)
        );

        // then
        assertThat(registry.get(ScrobblerProvider.LASTFM))
                .isSameAs(lastFmProvider);

        assertThat(registry.get(ScrobblerProvider.LIBREFM))
                .isSameAs(libreFmProvider);
    }

    @Test
    void shouldReturnNullWhenProviderNotRegistered() {
        // given
        when(lastFmProvider.provider())
                .thenReturn(ScrobblerProvider.LASTFM);

        ScrobbleProviderRegistry registry = new ScrobbleProviderRegistry(
                List.of(lastFmProvider)
        );

        // when
        ScrobbleProviderPort result = registry.get(ScrobblerProvider.LIBREFM);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldCreateEmptyRegistryWhenNoProvidersRegistered() {
        // given / when
        ScrobbleProviderRegistry registry = new ScrobbleProviderRegistry(
                List.of()
        );

        // then
        assertThat(registry.get(ScrobblerProvider.LASTFM)).isNull();
        assertThat(registry.get(ScrobblerProvider.LIBREFM)).isNull();
    }

    @Test
    void shouldThrowExceptionWhenDuplicateProvidersRegistered() {
        // given
        when(lastFmProvider.provider())
                .thenReturn(ScrobblerProvider.LASTFM);
        when(libreFmProvider.provider())
                .thenReturn(ScrobblerProvider.LASTFM);

        // when / then
        assertThatThrownBy(() -> new ScrobbleProviderRegistry(
                List.of(lastFmProvider, libreFmProvider)
        )).isInstanceOf(IllegalStateException.class);
    }
}
