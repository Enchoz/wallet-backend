package com.conceptgroup.wallet.common;

import java.time.Instant;
import java.util.List;

public record ApiError(
		String code,
		String message,
		int status,
		String path,
		Instant timestamp,
		List<FieldError> fields) {

	public ApiError {
		fields = fields == null ? List.of() : List.copyOf(fields);
	}

	public static ApiError of(String code, String message, int status, String path, Instant timestamp,
			List<FieldError> fields) {
		return new ApiError(code, message, status, path, timestamp, fields);
	}

	public static ApiError from(ApiException ex, String path, Instant timestamp) {
		List<FieldError> fields = ex.fields().stream()
				.map(v -> new FieldError(v.field(), v.message()))
				.toList();
		return new ApiError(ex.code(), ex.getMessage(), ex.status(), path, timestamp, fields);
	}

	public record FieldError(String field, String message) {
	}

}
