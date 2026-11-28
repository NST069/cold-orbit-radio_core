package com.coradio.notification.application.service;

import com.coradio.notification.domain.enums.ScrobbleResult;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderPort;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderRegistryPort;
import com.coradio.notification.domain.port.in.ProcessScrobbleEventUseCase;
import com.coradio.notification.infrastructure.exception.ScrobbleProviderNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProcessScrobbleEventService implements ProcessScrobbleEventUseCase {

    private final ScrobbleProviderRegistryPort registry;

    @Override
    public boolean scrobble(UUID eventId, ScrobbleTrack track, long playedAt) {

        try {
            ScrobbleProviderPort provider = registry.get(track.provider());
            if(provider == null) throw new ScrobbleProviderNotFoundException(track.provider().name());

            String trackName = track.artist() + " - " + track.title();
            if(provider.enabled()) {
                log.debug("Scrobbling {} by {}", trackName, track.provider());

                ScrobbleResult result = provider.scrobble(track, playedAt);
                if (result.equals(ScrobbleResult.TIMEOUT))
                    log.warn("Timeout scrobbling {} by {}", eventId, track.provider());
            }
            else {
                log.debug("Scrobbling {} by {} skipped. Provider is inactive", trackName, track.provider());
            }
            return true;
        } catch (Exception ex) {
            log.error("Error scrobbling {} by {}", eventId, track.provider(), ex);
            return false;
        }

    }
}
