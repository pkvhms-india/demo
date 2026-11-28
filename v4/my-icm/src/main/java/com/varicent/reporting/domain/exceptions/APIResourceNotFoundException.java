package com.varicent.reporting.domain.exceptions;

public class APIResourceNotFoundException extends RuntimeException {
	public APIResourceNotFoundException() {
	}

	public APIResourceNotFoundException(String message, Throwable cause) {
		super(message, cause);
	}

	public APIResourceNotFoundException(String message) {
		super(message);
	}

	public APIResourceNotFoundException(Throwable cause) {
		super(cause);
	}
}
