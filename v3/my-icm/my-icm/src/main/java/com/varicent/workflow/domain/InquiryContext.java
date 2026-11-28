package com.varicent.workflow.domain;

import com.varicent.security.domain.UserAccount;

public class InquiryContext {
	private final int inquiryId;
	private final boolean creator;
	private final boolean handler;
	private final boolean activeHandler;
	private final boolean isAssigned;

	public static boolean isCreator(WorkflowInquiry inquiry) {
		return UserAccount.getCurrent().getPayeeId().equals(inquiry.getCreatorId());
	}

	public static boolean isAssigned(WorkflowInquiry inquiry) {
		return inquiry.getDisputeAssignedToGroupID() == inquiry.getPayeeGroupID();
	}

	public InquiryContext(WorkflowInquiry inquiry, boolean handler, boolean activeHandler) {
		this.inquiryId = inquiry.getId();
		this.creator = isCreator(inquiry);
		this.handler = handler;
		this.activeHandler = activeHandler;
		this.isAssigned = isAssigned(inquiry);
	}

	public boolean canView() {
		return this.creator || this.handler || this.activeHandler;
	}

	public int getInquiryId() {
		return this.inquiryId;
	}

	public boolean isActiveHandler() {
		return this.activeHandler;
	}

	public boolean isCreator() {
		return this.creator;
	}

	public boolean isHandler() {
		return this.handler;
	}

	public boolean isAssigned() {
		return this.isAssigned;
	}
}
