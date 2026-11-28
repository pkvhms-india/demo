package com.varicent.workflow.domain;

import java.util.Date;

import com.varicent.common.payee.domain.Payee;

public class WorkflowInquiry {
	private final int id;
	private final Payee creator;
	private final Date created;
	private final Date updated;
	private final Status status;
	private final int category;
	private final WorkflowObject object;
	private String token;
	private Payee assignee;
	private Payee updater;
	private int disputeAssignedToGroupID;
	private int payeeGroupID;
	private Date returnDate;
	private boolean isNew;

	public WorkflowInquiry(int id, Payee creator, Date created, Date updated, Status status, int category,
			WorkflowObject object) {
		this.id = id;
		this.creator = new Payee(creator);
		this.created = new Date(created.getTime());
		this.updated = new Date(updated.getTime());
		this.status = status;
		this.category = category;
		this.object = new WorkflowObject(object);
		this.disputeAssignedToGroupID = -1;
		this.payeeGroupID = -1;
		this.returnDate = null;
	}

	public Payee getAssignee() {
		return this.assignee;
	}

	public Payee getUpdater() {
		return this.updater;
	}

	public int getCategory() {
		return this.category;
	}

	public String getToken() {
		return this.token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public Date getCreated() {
		return (Date) this.created.clone();
	}

	public Date getUpdated() {
		return (Date) this.updated.clone();
	}

	public Payee getCreator() {
		return new Payee(this.creator);
	}

	public String getCreatorId() {
		return this.creator.getId();
	}

	public String getCreatorName() {
		return this.creator.getName();
	}

	public int getId() {
		return this.id;
	}

	public WorkflowObject getObject() {
		return this.object;
	}

	public Status getStatus() {
		return this.status;
	}

	public boolean isClosed() {
		return this.status.equals(WorkflowInquiry.Status.CLOSED);
	}

	public void setAssignee(Payee assignee) {
		this.assignee = assignee;
	}

	public void setUpdater(Payee updater) {
		this.updater = updater;
	}

	public int getDisputeAssignedToGroupID() {
		return this.disputeAssignedToGroupID;
	}

	public void setDisputeAssignedToGroupID(int groupID) {
		this.disputeAssignedToGroupID = groupID;
	}

	public int getPayeeGroupID() {
		return this.payeeGroupID;
	}

	public void setPayeeGroupID(int groupID) {
		this.payeeGroupID = groupID;
	}

	public Date getReturnDate() {
		return this.returnDate;
	}

	public void setReturnDate(Date date) {
		this.returnDate = date;
	}

	public boolean getIsNew() {
		return this.isNew;
	}

	public void setIsNew(boolean isNew) {
		this.isNew = isNew;
	}

	public static enum Status {
		OPEN, INVALID, FIXED, CLOSED;
	}

	public static enum Action {
		INQUIRY_OPEN(4), INQUIRY_RETURNED(6), INQUIRY_ESCALATED(7), INQUIRY_RESUBMITTED(8), INQUIRY_COMMENTED(9),
		INQUIRY_CLOSED(10);

		private Action(int value) {
		}

		public static int toActionCode(Action action) {
			switch (action) {
			case INQUIRY_OPEN:
				return 4;
			case INQUIRY_RETURNED:
				return 6;
			case INQUIRY_ESCALATED:
				return 7;
			case INQUIRY_RESUBMITTED:
				return 8;
			case INQUIRY_COMMENTED:
				return 9;
			case INQUIRY_CLOSED:
				return 10;
			default:
				return 4;
			}
		}

		public static Action toAction(int i) {
			switch (i) {
			case 4:
				return INQUIRY_OPEN;
			case 5:
			default:
				return INQUIRY_OPEN;
			case 6:
				return INQUIRY_RETURNED;
			case 7:
				return INQUIRY_ESCALATED;
			case 8:
				return INQUIRY_RESUBMITTED;
			case 9:
				return INQUIRY_COMMENTED;
			case 10:
				return INQUIRY_CLOSED;
			}
		}
	}
}
