package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.infrastructure.exception.UnimplementedEventException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomingEventValidatorRegistryTest {

    @Mock
    private IncomingEventValidator errorValidator;

    @Mock
    private IncomingEventValidator scrobbleValidator;

    @Test
    void get_shouldReturnCorrectValidator() {
        // Arrange
        when(errorValidator.supports()).thenReturn(EventType.ERROR);
        when(scrobbleValidator.supports()).thenReturn(EventType.SCROBBLE);

        IncomingEventValidatorRegistry registry =
                new IncomingEventValidatorRegistry(
                        List.of(errorValidator, scrobbleValidator)
                );

        // Act
        IncomingEventValidator result = registry.get(EventType.ERROR);

        // Assert
        assertSame(errorValidator, result);
    }

    @Test
    void get_shouldReturnScrobbleValidator_whenScrobbleRequested() {
        // Arrange
        when(errorValidator.supports()).thenReturn(EventType.ERROR);
        when(scrobbleValidator.supports()).thenReturn(EventType.SCROBBLE);

        IncomingEventValidatorRegistry registry =
                new IncomingEventValidatorRegistry(
                        List.of(errorValidator, scrobbleValidator)
                );

        // Act
        IncomingEventValidator result = registry.get(EventType.SCROBBLE);

        // Assert
        assertSame(scrobbleValidator, result);
    }

    @Test
    void get_shouldThrowUnimplementedEventException_whenValidatorNotFound() {
        // Arrange
        when(errorValidator.supports()).thenReturn(EventType.ERROR);

        IncomingEventValidatorRegistry registry =
                new IncomingEventValidatorRegistry(List.of(errorValidator));

        // Act & Assert
        UnimplementedEventException exception = assertThrows(
                UnimplementedEventException.class,
                () -> registry.get(EventType.SCROBBLE)
        );

        assertEquals(
                "Event SCROBBLE is not implemented yet",
                exception.getMessage()
        );
    }

    @Test
    void constructor_shouldThrowException_whenDuplicateEventTypesRegistered() {
        // Arrange
        when(errorValidator.supports()).thenReturn(EventType.ERROR);
        when(scrobbleValidator.supports()).thenReturn(EventType.ERROR);

        // Act & Assert
        assertThrows(
                IllegalStateException.class,
                () -> new IncomingEventValidatorRegistry(
                        List.of(errorValidator, scrobbleValidator)
                )
        );
    }

    @Test
    void constructor_shouldCreateEmptyRegistry_whenNoValidatorsProvided() {
        // Arrange & Act
        IncomingEventValidatorRegistry registry =
                new IncomingEventValidatorRegistry(List.of());

        // Assert
        assertNotNull(registry);
    }
}
