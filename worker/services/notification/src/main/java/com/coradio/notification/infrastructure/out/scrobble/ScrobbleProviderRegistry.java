package com.coradio.notification.infrastructure.out.scrobble;

import com.coradio.notification.domain.enums.ScrobblerProvider;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderPort;
import com.coradio.notification.domain.port.out.scrobble.ScrobbleProviderRegistryPort;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ScrobbleProviderRegistry implements ScrobbleProviderRegistryPort {

    private final Map<ScrobblerProvider, ScrobbleProviderPort> providers;

    public ScrobbleProviderRegistry(List<ScrobbleProviderPort> providersList){
        this.providers = providersList.stream()
                .collect(Collectors.toUnmodifiableMap(
                        ScrobbleProviderPort::provider,
                        Function.identity()
                ));
    }

    @Override
    public ScrobbleProviderPort get(ScrobblerProvider provider) {
        return providers.get(provider);
    }

}
