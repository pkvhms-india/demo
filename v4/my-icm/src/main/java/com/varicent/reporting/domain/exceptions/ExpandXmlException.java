package com.varicent.reporting.domain.exceptions;

import com.varicent.reporting.domain.Rendering;

public class ExpandXmlException extends Exception {
	private static final long serialVersionUID = 1L;
	private final Rendering errorPage;

	public ExpandXmlException(Throwable cause, Rendering errorPage) {
		super(cause);
		this.errorPage = errorPage;
	}

	public Rendering getErrorPage() {
		return this.errorPage;
	}
}
