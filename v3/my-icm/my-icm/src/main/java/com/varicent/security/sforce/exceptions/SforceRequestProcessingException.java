package com.varicent.security.sforce.exceptions;

import org.springframework.security.core.AuthenticationException;

public class SforceRequestProcessingException extends AuthenticationException {
	private static final long serialVersionUID = 1L;

	public SforceRequestProcessingException(String msg) {
		super(msg);
	}

	public SforceRequestProcessingException(String msg, Object extraInformation) {
		super(msg, extraInformation);
	}

	public SforceRequestProcessingException(String msg, Throwable t) {
		super(msg, t);
	}
}
