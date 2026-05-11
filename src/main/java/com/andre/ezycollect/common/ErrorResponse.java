package com.andre.ezycollect.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
    String error,
    String message,
    List<FieldError> details,
    String gatewayError
) {
    public static ErrorResponse of(String error, String message) {
        return new ErrorResponse(error, message, null, null);
    }
    public static ErrorResponse validation(String message, List<FieldError> details) {
        return new ErrorResponse("validation_failed", message, details, null);
    }
    public static ErrorResponse gatewayDeclined(String reason) {
        return new ErrorResponse("gateway_declined", "Card declined by gateway", null, reason);
    }
    public record FieldError(String field, String message) {}
}
