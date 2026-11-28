package com.varicent.workflow.service;

import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.config.service.ConfigManager;
import com.varicent.common.payee.domain.Payee;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.FileExistsException;
import com.varicent.core.exceptions.InvalidFileTypeException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.mail.Mailer;
import com.varicent.core.upload.UploadedFileValidator;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.dao.WorkflowInquiryDao;
import com.varicent.workflow.dao.WorkflowSignoffDao;
import com.varicent.workflow.domain.DefaultInquiryCategory;
import com.varicent.workflow.domain.InquiryCategory;
import com.varicent.workflow.domain.InquiryComment;
import com.varicent.workflow.domain.InquiryContext;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowInquiryCollection;
import com.varicent.workflow.domain.WorkflowObject;
import com.varicent.workflow.domain.WorkflowSignoff;

@Service("workflowManager")
@Transactional(readOnly = true)
public class WorkflowManagerImpl implements WorkflowManager {
	private final AuditDao auditDao;
	private final WorkflowDao workflowDao;
	private final WorkflowInquiryDao workflowInquiryDao;
	private final WorkflowSignoffDao workflowSignoffDao;
	private final ConfigManager configManager;
	private final Mailer mailer;
	private final Messages messages;

	private UploadedFileValidator uploadedFileValidator = new UploadedFileValidator();

	@Autowired(required = false)
	public void setUploadedFileValidator(UploadedFileValidator uploadedFileValidator) {
		this.uploadedFileValidator = uploadedFileValidator;
	}

	@Autowired
	public WorkflowManagerImpl(AuditDao auditDao, WorkflowDao workflowDao, WorkflowInquiryDao workflowInquiryDao,
			WorkflowSignoffDao workflowSignoffDao, ConfigManager configManager, Mailer mailer, Messages messages) {
		this.auditDao = auditDao;
		this.workflowDao = workflowDao;
		this.workflowInquiryDao = workflowInquiryDao;
		this.workflowSignoffDao = workflowSignoffDao;
		this.configManager = configManager;
		this.mailer = mailer;
		this.messages = messages;
	}

	@Override
	@Transactional(readOnly = false)
	public void approve(int signoffId, int nodeId) {
		List<Integer> next = this.workflowSignoffDao.approve(signoffId, nodeId);
		if (this.workflowSignoffDao.isSignoffComplete(signoffId)) {
			WorkflowSignoff signoff = this.workflowSignoffDao.getSignoffNode(signoffId, nodeId);
			this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
					new Message(Messages.Key.EVENT_SIGNOFF_COMPLETE, new Object[0]),
					new Message(Messages.Key.EVENT_SIGNOFF_COMPLETE_MESSAGE,
							new Object[] { signoff.getObject().toString() }));
		}

		if (this.configManager.alertUsersToSignoff()) {
			this.alertToSignoff(signoffId, next);
		}

	}

	@Override
	@Transactional(readOnly = false)
	public void assign(int inquiryId) {
		if (this.workflowInquiryDao.isActiveHandler(inquiryId)) {
			this.workflowInquiryDao.updateAssignee(inquiryId, UserAccount.getCurrent().getPayeeId());
		}

	}

	@Override
	@Transactional(readOnly = false)
	public void attach(int inquiryId, MultipartFile attachment)
			throws InvalidFileTypeException, FileExistsException, DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			InquiryContext context = this.getInquiryContext(inquiry);
			if (context.canView()) {
				if (!this.isAllowedType(attachment)) {
					throw new InvalidFileTypeException();
				} else {
					List<String> attachments = this.workflowInquiryDao.getAttachments(inquiryId);
					boolean uniqueFile = !attachments.contains(attachment.getOriginalFilename());
					if (!uniqueFile) {
						throw new FileExistsException();
					} else {
						this.workflowInquiryDao.attach(inquiry, attachment);
					}
				}
			}
		}
	}

	private boolean isAllowedType(MultipartFile attachment) {
		return this.uploadedFileValidator.isAcceptable(attachment);
	}

	@Override
	public boolean canAdjust(String planId) {
		return this.workflowDao.canAdjust(planId);
	}

	@Override
	@Transactional(readOnly = false)
	public void close(int inquiryId) throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			if (!inquiry.isClosed()) {
				this.workflowInquiryDao.close(inquiry);
				this.workflowInquiryDao.updateStatus(inquiryId, WorkflowInquiry.Status.CLOSED);
				this.workflowInquiryDao.updateLastAction(inquiryId, UserAccount.getCurrent().getPayeeId(),
						WorkflowInquiry.Action.INQUIRY_CLOSED);
				this.comment(inquiryId, this.messages.getHTMLDecodedMessage(Messages.Key.EVENT_INQUIRY_CLOSE_COMMENT,
						LocaleContextHolder.getLocale()), false);
				if (this.configManager.alertUsersToInquiry()) {
					this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_CLOSED,
							UserAccount.getCurrent().getPayeeId(), UserAccount.getCurrent().getName());
				}

				this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_CLOSE, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_CLOSE_MESSAGE, new Object[] { inquiry.getId() }));
			}

		}
	}

	@Override
	@Transactional(readOnly = false)
	public void comment(int inquiryId, String comment, boolean sendAlert) throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			InquiryContext context = this.getInquiryContext(inquiry);
			if (context.canView() && StringUtils.hasText(comment)) {
				this.workflowInquiryDao.comment(inquiry, comment);
			}

			if (this.configManager.alertUsersToInquiry() && sendAlert) {
				this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_COMMENTED,
						UserAccount.getCurrent().getPayeeId(), UserAccount.getCurrent().getName());
			}

		}
	}

	@Override
	@Transactional(readOnly = false)
	public void escalate(int inquiryId) throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			if (this.workflowInquiryDao.isActiveHandler(inquiryId)) {
				this.workflowInquiryDao.updateAssignee(inquiryId, (String) null);
				this.workflowInquiryDao.escalate(inquiry);
				this.comment(inquiryId, this.messages.getHTMLDecodedMessage(Messages.Key.EVENT_INQUIRY_ESCALATE_COMMENT,
						LocaleContextHolder.getLocale()), false);
				if (this.configManager.alertUsersToInquiry()) {
					this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_ESCALATED,
							UserAccount.getCurrent().getPayeeId(), UserAccount.getCurrent().getName());
				}

				this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_ESCALATE, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_ESCALATE_MESSAGE, new Object[] { inquiryId }));
			}

		}
	}

	@Override
	public List<WorkflowSignoff> getAssignedSignoffs() {
		return this.workflowSignoffDao.getAssignedSignoffs();
	}

	@Override
	public List<String> getAttachments(int inquiryId) {
		return this.workflowInquiryDao.getAttachments(inquiryId);
	}

	@Override
	public Map<Integer, DefaultInquiryCategory> getDefaultCategories() {
		Map<Integer, DefaultInquiryCategory> categories = new LinkedHashMap();
		categories.put(0, new DefaultInquiryCategory(0, Messages.Key.INQUIRIES_CATEGORY_NONE.toString()));
		return categories;
	}

	@Override
	public Map<Integer, InquiryCategory> getUserDefinedCategories() {
		Map<Integer, InquiryCategory> categories = new LinkedHashMap();
		categories.putAll(this.workflowInquiryDao.getCategories());
		return categories;
	}

	@Override
	public List<InquiryComment> getComments(int inquiryId) {
		return this.workflowInquiryDao.getComments(inquiryId);
	}

	@Override
	public WorkflowInquiry getInquiry(int inquiryId) {
		return this.workflowInquiryDao.getInquiry(inquiryId);
	}

	@Override
	public List<Integer> getGroupsByPayee(String payeeId) {
		return this.workflowDao.getGroupsByPayee(payeeId);
	}

	@Override
	public InquiryContext getInquiryContext(WorkflowInquiry inquiry) throws DatabaseConcurrencyException {
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			int inquiryId = inquiry.getId();
			return new InquiryContext(inquiry, this.workflowInquiryDao.isHandler(inquiryId),
					this.workflowInquiryDao.isActiveHandler(inquiryId));
		}
	}

	@Override
	public WorkflowInquiryCollection getOpenAndClosedInquiries() {
		return this.workflowInquiryDao.getOpenAndClosedInquiries();
	}

	@Override
	public List<WorkflowSignoff> getSignoffLog() {
		return this.workflowSignoffDao.getSignoffLog();
	}

	@Override
	@Transactional(readOnly = false)
	public boolean inquire(String objectId, WorkflowObject.Type objectType, int category, MultipartFile attachment,
			String comment) throws Exception {
		WorkflowInquiry inquiry = this.workflowInquiryDao.inquire(objectId, objectType, category);
		boolean result = true;
		if (attachment != null && !attachment.isEmpty()) {
			if (this.isAllowedType(attachment)) {
				this.workflowInquiryDao.attach(inquiry, attachment);
			} else {
				result = false;
			}
		} else if (attachment != null && !attachment.getOriginalFilename().equals("")) {
			return false;
		}

		if (StringUtils.hasText(comment)) {
			this.workflowInquiryDao.comment(inquiry, comment);
		}

		if (this.configManager.alertUsersToInquiry()) {
			this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_OPEN, UserAccount.getCurrent().getPayeeId(),
					UserAccount.getCurrent().getName());
		}

		this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
				new Message(Messages.Key.EVENT_INQUIRY_OPEN, new Object[0]),
				new Message(Messages.Key.EVENT_INQUIRY_OPEN_MESSAGE, new Object[] { inquiry.getId() }));
		return result;
	}

	@Override
	public boolean inquiriesEnabled(String objectId, WorkflowObject.Type objectType) {
		return this.workflowInquiryDao.enabled(objectId, objectType);
	}

	@Override
	public boolean isInactive(int inquiryId) {
		return this.workflowInquiryDao.getActiveHandlers(inquiryId).isEmpty();
	}

	@Override
	public boolean hasInquiryTree(String inquiryId) {
		return this.workflowInquiryDao.getAssociatedInquiryTree(inquiryId) != 0;
	}

	@Override
	@Transactional(readOnly = false)
	public void reject(int inquiryId) throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			if (this.workflowInquiryDao.isActiveHandler(inquiryId)) {
				this.workflowInquiryDao.reject(inquiry);
				if (this.configManager.alertUsersToInquiry()) {
					this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_RETURNED,
							UserAccount.getCurrent().getPayeeId(), UserAccount.getCurrent().getName());
				}

				this.comment(inquiryId, this.messages.getHTMLDecodedMessage(Messages.Key.EVENT_INQUIRY_REJECT_COMMENT,
						LocaleContextHolder.getLocale()), false);
				this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_REJECT, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_REJECT_MESSAGE, new Object[] { inquiry.getId() }));
			}

		}
	}

	@Override
	@Transactional(readOnly = false)
	public void resubmit(int inquiryId) throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			if (InquiryContext.isCreator(inquiry) && this.isInactive(inquiryId)) {
				this.workflowInquiryDao.resubmit(inquiry, UserAccount.getCurrent().getPayeeId());
				this.comment(inquiryId, this.messages.getHTMLDecodedMessage(Messages.Key.EVENT_INQUIRY_RESUBMIT_COMMENT,
						LocaleContextHolder.getLocale()), false);
				if (this.configManager.alertUsersToInquiry()) {
					this.alertToInquiry(inquiry, WorkflowInquiry.Action.INQUIRY_RESUBMITTED,
							UserAccount.getCurrent().getPayeeId(), UserAccount.getCurrent().getName());
				}

				this.auditDao.log(new Message(Messages.Key.MODULE_WORKFLOW, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_RESUBMIT, new Object[0]),
						new Message(Messages.Key.EVENT_INQUIRY_RESUBMIT_MESSAGE, new Object[] { inquiryId }));
			}

		}
	}

	@Override
	public void streamAttachment(int inquiryId, String name, OutputStream outStream)
			throws DatabaseConcurrencyException {
		WorkflowInquiry inquiry = this.workflowInquiryDao.getInquiry(inquiryId);
		if (inquiry == null) {
			throw new DatabaseConcurrencyException(
					new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
		} else {
			InquiryContext context = this.getInquiryContext(inquiry);
			if (context.canView()) {
				this.workflowInquiryDao.streamAttachment(inquiryId, name, outStream);
			}

		}
	}

	@Override
	@Transactional(readOnly = false)
	public void unassign(int inquiryId) {
		this.workflowInquiryDao.updateAssignee(inquiryId, (String) null);
	}

	private void alertToInquiry(WorkflowInquiry inquiry, WorkflowInquiry.Action action, String userID,
			String userName) {
		String subject;
		String content;
		switch (action) {
		case INQUIRY_CLOSED:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_CLOSED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_CLOSED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			break;
		case INQUIRY_COMMENTED:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_COMMENTED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_COMMENTED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			break;
		case INQUIRY_ESCALATED:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_ESCALATED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_ESCALATED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			break;
		case INQUIRY_OPEN:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_OPEN,
					LocaleContextHolder.getLocale(), userID, userName, inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_OPEN,
					LocaleContextHolder.getLocale(), userID, userName, inquiry.getId());
			break;
		case INQUIRY_RETURNED:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_RETURNED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_RETURNED,
					LocaleContextHolder.getLocale(), inquiry.getId());
			break;
		case INQUIRY_RESUBMITTED:
			subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_RESUBMITTED,
					LocaleContextHolder.getLocale(), userID, userName, inquiry.getId());
			content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_INQUIRY_RESUBMITTED,
					LocaleContextHolder.getLocale(), userID, userName, inquiry.getId());
			break;
		default:
			subject = "";
			content = "";
		}

		List<Payee> recipients = this.workflowInquiryDao.getInquiryEmailAlertReceivers(inquiry, action);

		try {
			this.mailer.send(recipients, subject, content, this.configManager.isModelUnicode());
		} catch (Exception var9) {
		}

	}

	private void alertToSignoff(int signoffId, List<Integer> nodeIds) {
		new SimpleMailMessage();
		String subject = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_SIGNOFF_SUBJECT,
				LocaleContextHolder.getLocale());
		String content = this.messages.getMessage(Messages.Key.EMAIL_WORKFLOW_SIGNOFF_MESSAGE,
				LocaleContextHolder.getLocale());

		for (int nodeId : nodeIds) {
			List<Payee> recipients = this.workflowSignoffDao.getAssignedMembers(signoffId, nodeId);

			try {
				this.mailer.send(recipients, subject, content, this.configManager.isModelUnicode());
			} catch (Exception var10) {
			}
		}

	}
}
