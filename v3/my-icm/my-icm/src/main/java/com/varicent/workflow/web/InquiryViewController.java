package com.varicent.workflow.web;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.FileExistsException;
import com.varicent.core.exceptions.InvalidFileTypeException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.domain.InquiryContext;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class InquiryViewController {
	private static final String REDIRECT_VIEW = "redirect:/inquiries/view.do?id=%s&subtype=%s&status=%s";
	private final WorkflowManager workflowManager;

	@Autowired
	public InquiryViewController(WorkflowManager workflowManager) {
		this.workflowManager = workflowManager;
	}

	boolean isTokenValid(InquiryActionCommand cmd) {
		return cmd.getToken() != null && cmd.getToken().equals(UserAccount.getCurrent().getToken());
	}

	@RequestMapping({ "/inquiries/view/update.do" })
	public String update(@ModelAttribute("command") InquiryActionCommand cmd,
			@RequestParam(value = "subtype", required = false, defaultValue = "-1") int subType,
			@RequestParam(value = "status", required = false, defaultValue = "-1") int status,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			if (inquiry == null || inquiry.isClosed()) {
				throw new DatabaseConcurrencyException(
						new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
			}

			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				if (cmd.hasAttachment()) {
					try {
						this.workflowManager.attach(inquiryId, cmd.getAttachment());
					} catch (InvalidFileTypeException var9) {
						request.getSession().setAttribute("msgKey", "error.inquiry.update.attachment.invalid");
					} catch (FileExistsException var10) {
						request.getSession().setAttribute("msgKey", "error.inquiry.update.attachment.exists");
					}
				} else if (cmd.getAttachment() != null && !cmd.getAttachment().getOriginalFilename().equals("")) {
					request.getSession().setAttribute("msgKey", "error.inquiry.update.attachment.empty");
				}

				if (cmd.hasComment()) {
					this.workflowManager.comment(inquiryId, cmd.getComment(), true);
				}
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
		}

		return String.format("redirect:/inquiries/view.do?id=%s&subtype=%s&status=%s", inquiryId, subType, status);
	}
}
