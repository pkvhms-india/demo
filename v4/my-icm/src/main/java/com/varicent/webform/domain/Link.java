package com.varicent.webform.domain;

import java.util.Collection;

import com.varicent.reporting.domain.LinkParam;

public class Link {
	private final String document;
	private final Collection<LinkParam> params;

	public Link(String document, Collection<LinkParam> params) {
		this.document = document;
		this.params = params;
	}

	public Link(Link link) {
		this(link.document, link.params);
	}

	public String getDocument() {
		return this.document;
	}

	public Collection<LinkParam> getParams() {
		return this.params;
	}
}
