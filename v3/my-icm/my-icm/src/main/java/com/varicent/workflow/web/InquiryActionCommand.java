package com.varicent.workflow.web;

import org.springframework.web.multipart.MultipartFile;

import com.varicent.security.domain.CSRFCommand;

public class InquiryActionCommand extends CSRFCommand {
	private int id;
	private String comment;
	private MultipartFile attachment;

	public MultipartFile getAttachment() {
		return this.attachment;
	}

	public String getComment() {
		return this.comment;
	}

	public int getId() {
		return this.id;
	}

	public boolean hasAttachment() {
		return this.attachment != null && !this.attachment.isEmpty();
	}

	public boolean hasComment() {
		return this.comment != null && this.comment.length() > 0;
	}

	public void setAttachment(MultipartFile attachment) {
		this.attachment = attachment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}

	public void setId(int id) {
		this.id = id;
	}
}
