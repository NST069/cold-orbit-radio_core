package com.coradio.notification.infrastructure.out.messaging.nostr;

import lombok.RequiredArgsConstructor;
import nostr.id.Identity;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class NostrIdentityProvider {

    private static final Pattern HEX_KEY_PATTERN =  Pattern.compile("^[0-9a-fA-F]{64}$");

    private final NostrProperties properties;

    public Identity load() {
        try {
            String privateKey = Files.readString(
                    properties.privateKeyPath(),
                    StandardCharsets.UTF_8
            ).strip();

            if (!HEX_KEY_PATTERN.matcher(privateKey).matches()) {
                throw new IllegalStateException(
                        "Invalid Nostr private key format"
                );
            }

            Identity identity = Identity.create(privateKey);

            // Force public key derivation during startup.
            identity.getPublicKey();

            return identity;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read Nostr private key",
                    e
            );
        }
    }
}
