package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class ErrorEventValidatorTest {

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private ErrorEventValidator validator;

    @Test
    void shouldSupportErrorEventType() {
        // when
        EventType result = validator.supports();

        // then
        assertThat(result).isEqualTo(EventType.ERROR);
    }

    @Test
    void shouldValidatePayloadSuccessfully() throws Exception {
        // given
        String payload = """
                {
                    "errorMessage": "Test error",
                    "sendEmail": true
                }
                """;

        ErrorEvent errorEvent = new ErrorEvent(
                "Test error",
                true
        );

        when(objectMapper.readValue(payload, ErrorEvent.class))
                .thenReturn(errorEvent);

        // when / then
        assertThatCode(() -> validator.validate(payload))
                .doesNotThrowAnyException();

        verify(objectMapper).readValue(payload, ErrorEvent.class);
    }

    @Test
    void shouldThrowInvalidEventPayloadExceptionWhenDeserializationFails()
            throws Exception {
        // given
        String payload = "invalid-json";

        JsonProcessingException cause =
                new JsonParseException(null, "Invalid JSON");

        when(objectMapper.readValue(payload, ErrorEvent.class))
                .thenThrow(cause);

        // when
        assertThatThrownBy(() -> validator.validate(payload))
                .isInstanceOf(InvalidEventPayloadException.class);

        // then
        verify(objectMapper).readValue(payload, ErrorEvent.class);
    }
}

