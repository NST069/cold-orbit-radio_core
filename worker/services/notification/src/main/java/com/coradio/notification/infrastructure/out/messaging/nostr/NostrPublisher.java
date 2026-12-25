package com.coradio.notification.infrastructure.out.messaging.nostr;

import com.coradio.notification.domain.model.NostrPost;
import com.coradio.notification.domain.port.out.messaging.NostrPublisherPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nostr.client.springwebsocket.NostrRelayClient;
import nostr.event.BaseTag;
import nostr.event.impl.GenericEvent;
import nostr.event.message.EventMessage;
import nostr.event.tag.GenericTag;
import nostr.id.Identity;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class NostrPublisher implements NostrPublisherPort {

    private final Identity identity;
    private final NostrRelayConfigProvider relayConfigProvider;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    @Override
    public boolean publish(NostrPost post) {
        try {
            GenericEvent event = createEvent(post);
            NostrPublishResult result = publishToRelays(event);

            log.info("Nostr publish completed: eventId={}, accepted={}/{}",
                    result.eventId(),
                    result.acceptingRelays().size(),
                    relayConfigProvider.getRelays().size()
            );

            result.acceptingRelays().forEach(relay ->
                    log.debug("Nostr relay accepted event: {}", relay)
            );

            result.failures().forEach((relay, reason) ->
                    log.warn("Nostr relay rejected event: relay={}, reason={}", relay, reason)
            );

            return result.accepted();

        } catch (Exception e) {
            log.error("Failed to publish Nostr event", e);
            return false;
        }
    }

    private GenericEvent createEvent(NostrPost post) {
        List<BaseTag> tags = post.tags() == null
                ? List.of()
                : post.tags().stream()
                .map(tag -> {
                    if (tag == null || tag.isEmpty()) {
                        throw new IllegalArgumentException("Nostr tag cannot be empty");
                    }

                    return (BaseTag) GenericTag.of(
                            tag.get(0),
                            tag.subList(1, tag.size()).toArray(String[]::new)
                    );
                })
                .toList();

        GenericEvent event = GenericEvent.builder()
                .pubKey(identity.getPublicKey())
                .kind(post.kind())
                .content(post.content())
                .tags(tags)
                .build();

        identity.sign(event);

        return event;
    }

    private NostrPublishResult publishToRelays(GenericEvent event) {
        List<String> relays = relayConfigProvider.getRelays();

        if (relays.isEmpty()) {
            throw new IllegalStateException("No Nostr relays configured");
        }

        List<CompletableFuture<RelayOutcome>> futures = relays.stream()
                .map(relay -> CompletableFuture.supplyAsync(
                        () -> publishToRelay(relay, event),
                        executor
                ))
                .toList();

        List<RelayOutcome> outcomes = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        List<String> acceptingRelays = outcomes.stream()
                .filter(RelayOutcome::accepted)
                .map(RelayOutcome::relay)
                .toList();

        Map<String, String> failures = outcomes.stream()
                .filter(outcome -> !outcome.accepted())
                .collect(Collectors.toMap(
                        RelayOutcome::relay,
                        RelayOutcome::reason
                ));

        return new NostrPublishResult(
                event.getId(),
                acceptingRelays,
                failures
        );
    }

    private RelayOutcome publishToRelay(
            String relay,
            GenericEvent event
    ) {

        try (NostrRelayClient client = new NostrRelayClient(relay)) {

            List<String> responses = client.send(new EventMessage(event));

            for (String response : responses) {
                JsonNode message = objectMapper.readTree(response);

                if (message.isArray()
                        && message.size() >= 4
                        && "OK".equals(message.get(0).asText())
                        && event.getId().equals(message.get(1).asText())) {

                    boolean accepted = message.get(2).asBoolean();

                    if (accepted) {
                        return RelayOutcome.success(relay);
                    }

                    return RelayOutcome.failure(
                            relay,
                            message.get(3).asText("Unknown rejection")
                    );
                }
            }

            return RelayOutcome.failure(
                    relay,
                    "Relay returned no matching OK response"
            );

        } catch (Exception e) {
            return RelayOutcome.failure(
                    relay,
                    e.getMessage() != null
                            ? e.getMessage()
                            : e.getClass().getSimpleName()
            );

        }
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

}
