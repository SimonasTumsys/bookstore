package com.bookworm.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Error body from the OpenAPI spec. Never carries stack traces or internal details. */
@Schema(name = "Error")
public record ApiError(String code, String message, List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }
}
