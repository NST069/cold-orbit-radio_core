package com.coradio.notification.infrastructure.out.messaging.nostr;

import nostr.id.Identity;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(NostrProperties.class)
public class NostrConfig {

    @Bean
    public Identity nostrIdentity(NostrIdentityProvider provider) {
        return provider.load();
    }
}
