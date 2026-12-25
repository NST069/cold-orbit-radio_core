package com.coradio.notification.domain.port.out.messaging;

import com.coradio.notification.domain.model.NostrPost;

public interface NostrPublisherPort {

    boolean publish(NostrPost post);
}
