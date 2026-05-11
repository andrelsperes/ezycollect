package com.andre.ezycollect.webhook.delivery;

public record AttemptOutcome(
    Integer httpStatus,         // null on network/timeout
    String responseBodyTruncated,
    String errorMessage          // null on success or HTTP failure with status
) {
    public boolean is2xx() {
        return httpStatus != null && httpStatus >= 200 && httpStatus < 300;
    }

    public boolean is4xxNonRetryable() {
        return httpStatus != null && httpStatus >= 400 && httpStatus < 500
            && httpStatus != 408 && httpStatus != 429;
    }

    public String shortReason() {
        if (httpStatus != null) return "HTTP " + httpStatus;
        return errorMessage != null ? errorMessage : "unknown";
    }
}
