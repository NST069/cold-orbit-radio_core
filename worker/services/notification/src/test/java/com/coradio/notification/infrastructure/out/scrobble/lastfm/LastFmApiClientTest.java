package com.coradio.notification.infrastructure.out.scrobble.lastfm;


import com.coradio.notification.domain.enums.ScrobbleResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LastFmApiClientTest {

    @Mock
    private LastFmResponseParser responseParser;

    @Mock
    @Qualifier("LastFm")
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @InjectMocks
    private LastFmApiClient lastFmApiClient;

    private URI uri;
    private MultiValueMap<String, String> form;

    @BeforeEach
    void setUp() {
        uri = URI.create("https://ws.audioscrobbler.com/2.0/");
        form = new LinkedMultiValueMap<>();
        form.add("method", "track.scrobble");
    }

    @Test
    void execute_shouldReturnParserResult_whenRequestSuccessful() {
        // Arrange
        String response = "successful response";
        ScrobbleResult expected = ScrobbleResult.SUCCESS;

        mockSuccessfulRequest(response);

        when(responseParser.validateResponse(response))
                .thenReturn(expected);

        // Act
        ScrobbleResult result = lastFmApiClient.execute(uri, form);

        // Assert
        assertEquals(expected, result);

        verify(responseParser).validateResponse(response);
        verify(restClient).post();
        verify(requestBodyUriSpec).uri(uri);
        verify(requestBodySpec).contentType(MediaType.APPLICATION_FORM_URLENCODED);
        verify(requestBodySpec).body(form);
        verify(responseSpec).body(String.class);
    }

    @Test
    void execute_shouldReturnTimeout_whenSocketTimeoutExceptionOccurs() {
        // Arrange
        SocketTimeoutException timeoutException =
                new SocketTimeoutException("Read timed out");

        mockRequestException(timeoutException);

        // Act
        ScrobbleResult result = lastFmApiClient.execute(uri, form);

        // Assert
        assertEquals(ScrobbleResult.TIMEOUT, result);

        verifyNoInteractions(responseParser);
    }

    @Test
    void execute_shouldReturnTimeout_whenSocketTimeoutIsNested() {
        // Arrange
        SocketTimeoutException timeoutException =
                new SocketTimeoutException("Read timed out");

        IOException nestedException =
                new IOException("Nested", timeoutException);

        mockRequestException(nestedException);

        // Act
        ScrobbleResult result = lastFmApiClient.execute(uri, form);

        // Assert
        assertEquals(ScrobbleResult.TIMEOUT, result);

        verifyNoInteractions(responseParser);
    }

    @Test
    void execute_shouldReturnFailure_whenNonTimeoutResourceAccessExceptionOccurs() {
        // Arrange
        IOException ioException = new IOException("Connection refused");

        mockRequestException(ioException);

        // Act
        ScrobbleResult result = lastFmApiClient.execute(uri, form);

        // Assert
        assertEquals(ScrobbleResult.FAILURE, result);

        verifyNoInteractions(responseParser);
    }

    private void mockSuccessfulRequest(String response) {
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(uri)).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .thenReturn(requestBodySpec);
        when(requestBodySpec.body(form)).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(String.class)).thenReturn(response);
    }

    private void mockRequestException(IOException cause) {
        when(restClient.post()).thenThrow(
                new ResourceAccessException("Request failed", cause)
        );
    }
}
