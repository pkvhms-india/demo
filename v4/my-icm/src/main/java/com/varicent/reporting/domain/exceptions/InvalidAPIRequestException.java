package com.varicent.reporting.domain.exceptions;

public class InvalidAPIRequestException extends RuntimeException {
	private static final long serialVersionUID = -7592570746330543067L;

	public InvalidAPIRequestException() {
	}

	public InvalidAPIRequestException(String message, Throwable cause) {
		super(message, cause);
	}

	public InvalidAPIRequestException(String message) {
		super(message);
	}

	public InvalidAPIRequestException(Throwable cause) {
		super(cause);
	}
}
