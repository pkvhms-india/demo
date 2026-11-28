package com.varicent.workflow.domain;

import java.util.Date;

import com.varicent.common.payee.domain.Payee;

public class InquiryComment {
	private final int id;
	private final int inquiryId;
	private final Payee author;
	private final Date created;
	private final String text;

	public InquiryComment(int id, int inquiryId, Payee author, Date created, String text) {
		this.id = id;
		this.inquiryId = inquiryId;
		this.author = author == null ? null : new Payee(author);
		this.created = new Date(created.getTime());
		this.text = text;
	}

	public Payee getAuthor() {
		return this.author == null ? null : new Payee(this.author);
	}

	public String getAuthorId() {
		return this.author == null ? null : this.author.getId();
	}

	public String getAuthorName() {
		return this.author == null ? null : this.author.getName();
	}

	public Date getCreated() {
		return (Date) this.created.clone();
	}

	public int getId() {
		return this.id;
	}

	public int getInquiryId() {
		return this.inquiryId;
	}

	public String getText() {
		return this.text;
	}
}
