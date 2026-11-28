package com.varicent.workflow.service;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.FileExistsException;
import com.varicent.core.exceptions.InvalidFileTypeException;
import com.varicent.workflow.domain.DefaultInquiryCategory;
import com.varicent.workflow.domain.InquiryCategory;
import com.varicent.workflow.domain.InquiryComment;
import com.varicent.workflow.domain.InquiryContext;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowInquiryCollection;
import com.varicent.workflow.domain.WorkflowObject;
import com.varicent.workflow.domain.WorkflowSignoff;

public interface WorkflowManager {
	void approve(int var1, int var2);

	void assign(int var1);

	void attach(int var1, MultipartFile var2)
			throws FileExistsException, InvalidFileTypeException, DatabaseConcurrencyException;

	boolean canAdjust(String var1);

	void close(int var1) throws DatabaseConcurrencyException;

	void comment(int var1, String var2, boolean var3) throws DatabaseConcurrencyException;

	void escalate(int var1) throws DatabaseConcurrencyException;

	List<WorkflowSignoff> getAssignedSignoffs();

	List<String> getAttachments(int var1);

	Map<Integer, DefaultInquiryCategory> getDefaultCategories();

	Map<Integer, InquiryCategory> getUserDefinedCategories();

	List<InquiryComment> getComments(int var1);

	WorkflowInquiry getInquiry(int var1);

	InquiryContext getInquiryContext(WorkflowInquiry var1) throws DatabaseConcurrencyException;

	WorkflowInquiryCollection getOpenAndClosedInquiries();

	List<WorkflowSignoff> getSignoffLog();

	boolean inquire(String var1, WorkflowObject.Type var2, int var3, MultipartFile var4, String var5) throws Exception;

	boolean inquiriesEnabled(String var1, WorkflowObject.Type var2);

	boolean isInactive(int var1);

	boolean hasInquiryTree(String var1);

	void reject(int var1) throws DatabaseConcurrencyException;

	void resubmit(int var1) throws DatabaseConcurrencyException;

	void streamAttachment(int var1, String var2, OutputStream var3) throws DatabaseConcurrencyException;

	void unassign(int var1);

	List<Integer> getGroupsByPayee(String var1);
}
