package com.coradio.notification.application.service;

import com.coradio.notification.domain.enums.ScrobbleResult;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderPort;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderRegistryPort;
import com.coradio.notification.domain.port.in.ProcessNowPlayingEventUseCase;
import com.coradio.notification.infrastructure.exception.ScrobbleProviderNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProcessNowPlayingEventService implements ProcessNowPlayingEventUseCase {

    private final ScrobbleProviderRegistryPort registry;

    @Override
    public boolean update(UUID eventId, ScrobbleTrack track, long expiresAt) {

        if (expiresAt >= 0 && expiresAt < Instant.now().getEpochSecond()) {
            log.info("Event {} expired. Skipping", eventId);
            return true;
        }

        try {
            ScrobbleProviderPort provider = registry.get(track.provider());
            if (provider == null) throw new ScrobbleProviderNotFoundException(track.provider().name());

            String trackName = track.artist() + " - " + track.title();
            if (provider.enabled() && provider.supportsNowPlaying()) {
                log.debug("Updating nowPlaying for {} to {}", trackName, track.provider());

                ScrobbleResult result = provider.updateNowPlaying(track);
                if (result.equals(ScrobbleResult.TIMEOUT))
                    log.warn("Timeout updating nowPlaying for {} by {}", eventId, track.provider());
            } else {
                log.debug("Updating nowPlaying for {} by {} skipped. {}", trackName, track.provider(),
                        provider.enabled() && !provider.supportsNowPlaying() ? "Provider does not support NowPlaying" : "Provider is inactive");
            }
            return true;
        } catch (Exception ex) {
            log.error("Error updating nowPlaying for {} by {}", eventId, track.provider(), ex);
            return false;
        }
    }

}
