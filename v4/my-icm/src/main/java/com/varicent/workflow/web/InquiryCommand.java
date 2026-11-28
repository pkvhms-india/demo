package com.varicent.workflow.web;

import org.springframework.web.multipart.MultipartFile;

import com.varicent.security.domain.CSRFCommand;

public class InquiryCommand extends CSRFCommand {
	private int category;
	private int objectType;
	private String objectId;
	private String comment;
	private MultipartFile attachment;

	public MultipartFile getAttachment() {
		return this.attachment;
	}

	public int getCategory() {
		return this.category;
	}

	public String getComment() {
		return this.comment;
	}

	public String getObjectId() {
		return this.objectId;
	}

	public int getObjectType() {
		return this.objectType;
	}

	public void setAttachment(MultipartFile attachment) {
		this.attachment = attachment;
	}

	public void setCategory(int category) {
		this.category = category;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}

	public void setObjectId(String objectId) {
		this.objectId = objectId;
	}

	public void setObjectType(int objectType) {
		this.objectType = objectType;
	}
}
