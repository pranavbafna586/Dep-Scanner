package com.example.depanalyzer.exception;

public class ExternalServiceException extends AnalysisException {
    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
