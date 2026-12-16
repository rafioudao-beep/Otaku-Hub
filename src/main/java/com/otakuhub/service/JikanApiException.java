package com.otakuhub.service;

import java.io.IOException;

/**
 * Error raised when the Jikan API cannot provide the requested data.
 * Carries a {@link Reason} so the UI can show a meaningful message.
 */
public class JikanApiException extends IOException {

    public enum Reason {
        NETWORK("Can't reach the Jikan API. Check your internet connection and try again."),
        RATE_LIMITED("Too many requests to the Jikan API. Wait a moment and try again."),
        SERVER_ERROR("The Jikan API is having trouble right now. Try again later."),
        CLIENT_ERROR("The Jikan API rejected the request."),
        INVALID_RESPONSE("The Jikan API returned unexpected data.");

        private final String userMessage;

        Reason(String userMessage) {
            this.userMessage = userMessage;
        }
    }

    private final Reason reason;

    public JikanApiException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public JikanApiException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }

    public String getUserMessage() {
        return reason.userMessage;
    }

    /** Message to display for any failure coming out of a background task. */
    public static String userMessageFor(Throwable error) {
        if (error instanceof JikanApiException) {
            return ((JikanApiException) error).getUserMessage();
        }
        return "Something went wrong while loading. Try again.";
    }
}
