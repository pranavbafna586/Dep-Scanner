package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.ExternalServiceException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.concurrent.Callable;

@Component
public class RetryExecutor {
    private static final int MAX_ATTEMPTS = 3;
    private static final long BASE_DELAY_MS = 400L;

    public <T> T execute(String operationName, Callable<T> action) {
        Exception last = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return action.call();
            } catch (Exception ex) {
                last = ex;
                if (!isRetryable(ex) || attempt == MAX_ATTEMPTS) {
                    break;
                }
                sleep(calculateBackoff(attempt));
            }
        }

        throw new ExternalServiceException(
                operationName + " failed after retries",
                last
        );
    }

    private boolean isRetryable(Exception ex) {
        if (ex instanceof HttpStatusCodeException httpEx) {
            HttpStatusCode code = httpEx.getStatusCode();
            return code.value() == 429 || code.is5xxServerError();
        }
        return ex instanceof RestClientException || ex instanceof IOException;
    }

    private long calculateBackoff(int attempt) {
        return (long) (BASE_DELAY_MS * Math.pow(2, attempt - 1));
    }

    private void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("Retry interrupted", e);
        }
    }
}
