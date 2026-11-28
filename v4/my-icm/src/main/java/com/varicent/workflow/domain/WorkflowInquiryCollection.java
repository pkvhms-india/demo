package com.varicent.workflow.domain;

import java.util.ArrayList;
import java.util.Collection;

public class WorkflowInquiryCollection {
	private Collection<WorkflowInquiry> unassignedInquiries = new ArrayList();
	private Collection<WorkflowInquiry> assignedInquiries = new ArrayList();
	private Collection<WorkflowInquiry> createdInquiries = new ArrayList();
	private Collection<WorkflowInquiry> inquiryLog = new ArrayList();

	public void addUnassignedInquiries(WorkflowInquiry inq) {
		this.unassignedInquiries.add(inq);
	}

	public Collection<WorkflowInquiry> getUnassignedInquiries() {
		return this.unassignedInquiries;
	}

	public int getUnassignedInquiriesCount() {
		return this.unassignedInquiries.size();
	}

	public int getUnassignedInquiriesCountOpen() {
		return this.getCountOpen(this.unassignedInquiries);
	}

	public void addAssignedInquiry(WorkflowInquiry inq) {
		this.assignedInquiries.add(inq);
	}

	public Collection<WorkflowInquiry> getAssignedInquiries() {
		return this.assignedInquiries;
	}

	public int getAssignedInquiriesCount() {
		return this.assignedInquiries.size();
	}

	public int getAssignedInquiriesCountOpen() {
		return this.getCountOpen(this.assignedInquiries);
	}

	public void addCreatedInquiries(Collection<WorkflowInquiry> inquiries) {
		this.createdInquiries.addAll(inquiries);
	}

	public Collection<WorkflowInquiry> getCreatedInquiries() {
		return this.createdInquiries;
	}

	public int getCreatedInquiriesCount() {
		return this.createdInquiries.size();
	}

	public int getCreatedInquiriesCountOpen() {
		return this.getCountOpen(this.createdInquiries);
	}

	public void addLogInquiry(WorkflowInquiry inq) {
		this.inquiryLog.add(inq);
	}

	public Collection<WorkflowInquiry> getInquiryLog() {
		return this.inquiryLog;
	}

	public int getInquiryLogCount() {
		return this.inquiryLog.size();
	}

	public int getInquiryLogCountOpen() {
		return this.getCountOpen(this.inquiryLog);
	}

	private int getCountOpen(Collection<WorkflowInquiry> inquiries) {
		int count = 0;

		for (WorkflowInquiry inq : inquiries) {
			if (inq.getStatus() == WorkflowInquiry.Status.OPEN) {
				++count;
			}
		}

		return count;
	}
}
