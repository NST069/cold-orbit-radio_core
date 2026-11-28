package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.infrastructure.exception.UnimplementedEventException;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class IncomingEventValidatorRegistry {

    private final Map<EventType, IncomingEventValidator> validators;

    public IncomingEventValidatorRegistry(
            List<IncomingEventValidator> validatorList
    ) {
        this.validators = validatorList.stream()
                .collect(Collectors.toUnmodifiableMap(
                        IncomingEventValidator::supports,
                        Function.identity()
                ));
    }

    public IncomingEventValidator get(EventType eventType) {
        IncomingEventValidator validator = validators.get(eventType);

        if (validator == null) {
            throw new UnimplementedEventException(eventType.name());
        }

        return validator;
    }
}
