package com.varicent.workflow.dao;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.varicent.common.payee.domain.Payee;
import com.varicent.workflow.domain.InquiryCategory;
import com.varicent.workflow.domain.InquiryComment;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowInquiryCollection;
import com.varicent.workflow.domain.WorkflowObject;

public interface WorkflowInquiryDao {
	void attach(WorkflowInquiry var1, MultipartFile var2);

	InquiryComment comment(WorkflowInquiry var1, String var2);

	void markInquiryAsUpdated(int var1);

	boolean enabled(String var1, WorkflowObject.Type var2);

	void escalate(WorkflowInquiry var1);

	List<Payee> getActiveHandlers(int var1);

	List<Payee> getInquiryEmailAlertReceivers(WorkflowInquiry var1, WorkflowInquiry.Action var2);

	int getAssociatedInquiryTree(String var1);

	List<String> getAttachments(int var1);

	Map<Integer, InquiryCategory> getCategories();

	List<InquiryComment> getComments(int var1);

	WorkflowInquiry getInquiry(int var1);

	WorkflowInquiryCollection getOpenAndClosedInquiries();

	WorkflowInquiry inquire(String var1, WorkflowObject.Type var2, int var3) throws Exception;

	boolean isActiveHandler(int var1);

	boolean isHandler(int var1);

	void reactivate(WorkflowInquiry var1);

	void reject(WorkflowInquiry var1);

	void close(WorkflowInquiry var1);

	void streamAttachment(int var1, String var2, OutputStream var3);

	void updateAssignee(int var1, String var2);

	void resubmit(WorkflowInquiry var1, String var2);

	void updateStatus(int var1, WorkflowInquiry.Status var2);

	void updateLastAction(int var1, String var2, WorkflowInquiry.Action var3);

	void updatePreviousAction(String var1);
}
