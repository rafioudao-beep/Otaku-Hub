package com.otakuhub.service;

import java.io.IOException;

/**
 * Error raised when the AniList API cannot provide the requested data.
 * Carries a {@link Reason} so the UI can show a meaningful message.
 */
public class AnimeApiException extends IOException {

    public enum Reason {
        NETWORK("Can't reach the AniList API. Check your internet connection and try again."),
        RATE_LIMITED("Too many requests to the AniList API. Wait a moment and try again."),
        SERVER_ERROR("The AniList API is having trouble right now. Try again later."),
        CLIENT_ERROR("The AniList API rejected the request."),
        INVALID_RESPONSE("The AniList API returned unexpected data.");

        private final String userMessage;

        Reason(String userMessage) {
            this.userMessage = userMessage;
        }
    }

    private final Reason reason;

    public AnimeApiException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public AnimeApiException(Reason reason, String message, Throwable cause) {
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
        if (error instanceof AnimeApiException) {
            return ((AnimeApiException) error).getUserMessage();
        }
        return "Something went wrong while loading. Try again.";
    }
}
