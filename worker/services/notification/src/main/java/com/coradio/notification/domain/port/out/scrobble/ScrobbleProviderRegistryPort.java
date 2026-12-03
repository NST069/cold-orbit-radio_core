package com.coradio.notification.domain.port.out.scrobble;

import com.coradio.notification.domain.enums.ScrobblerProvider;

public interface ScrobbleProviderRegistryPort {

    ScrobbleProviderPort get(ScrobblerProvider provider);

}
