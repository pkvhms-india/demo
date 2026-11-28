package com.varicent.workflow.web;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.varicent.common.messages.service.NavigationManager;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.util.Download;
import com.varicent.core.util.MessageNavigation;
import com.varicent.messages.domain.Message;
import com.varicent.payeeledger.domain.TailoredReport;
import com.varicent.reporting.service.ReportingManager;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.domain.InquiryContext;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowObject;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class InquiryController {
	private static final String REDIRECT_VIEW = "redirect:/inquiries/index.html";
	private static final String VIEW = "inquiries/view";
	private static final String REDIRECT_TO_INQUIRY = "redirect:/inquiries/view.do";
	private final WorkflowManager workflowManager;
	private final ReportingManager reportingManager;
	private final NavigationManager navigationManager;
	private static final double THUMBNAIL_MAX_SIZE = 160.0F;

	@Autowired
	public InquiryController(WorkflowManager workflowManager, ReportingManager reportingManager,
			NavigationManager navigationManager) {
		this.workflowManager = workflowManager;
		this.reportingManager = reportingManager;
		this.navigationManager = navigationManager;
	}

	boolean isTokenValid(InquiryActionCommand cmd) {
		return cmd.getToken() != null && cmd.getToken().equals(UserAccount.getCurrent().getToken());
	}

	@RequestMapping({ "/inquiries/close.do" })
	public String close(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.unassign(inquiryId);
				this.workflowManager.close(cmd.getId());
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/download.do" })
	public void download(@RequestParam("id") int inquiryId, @RequestParam("index") int index,
			HttpServletResponse response, HttpServletRequest request) throws IOException {
		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView()) {
				String fileName = this.workflowManager.getAttachments(inquiryId).get(index);
				Download.asAttachment(response, request, Download.FileType.GENERAL, fileName);
				this.workflowManager.streamAttachment(inquiryId, fileName, response.getOutputStream());
			}

		} catch (DatabaseConcurrencyException var8) {
		}
	}

	@RequestMapping({ "/inquiries/thumbnail.do" })
	public void thumbnail(@RequestParam("id") int inquiryId, @RequestParam("index") int index,
			HttpServletResponse response) throws IOException {
		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView()) {
				String fileName = this.workflowManager.getAttachments(inquiryId).get(index);
				ByteArrayOutputStream original = new ByteArrayOutputStream();
				this.workflowManager.streamAttachment(inquiryId, fileName, original);
				this.streamThumbnail(original, response.getOutputStream());
			}
		} catch (Exception var8) {
			response.sendRedirect("../images/document-thumb.png");
		}

	}

	@RequestMapping({ "/inquiries/escalate.do" })
	public String escalate(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.escalate(cmd.getId());
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/return.do" })
	public String reject(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.reject(cmd.getId());
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/resubmit.do" })
	public String resubmit(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.resubmit(cmd.getId());
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/submit.do" })
	public String submit(@ModelAttribute("inquiryCommand") InquiryCommand cmd, HttpServletRequest request) {
		String objectId = cmd.getObjectId();
		int objectType = cmd.getObjectType();
		if (objectType >= 0 && objectType <= WorkflowObject.Type.values().length - 1) {
			if (cmd.getToken() != null && cmd.getToken().equals(UserAccount.getCurrent().getToken())) {
				if (cmd.getComment().length() > 1000) {
					request.getSession().setAttribute("msgKey", "error.inquiry.comment");
					return "redirect:/inquiries/index.html";
				}

				WorkflowObject.Type workflowObjectType = WorkflowObject.Type.values()[objectType];
				if (workflowObjectType == WorkflowObject.Type.COMP_PLAN) {
					workflowObjectType = TailoredReport.isReport(objectId) ? WorkflowObject.Type.TAILORED_REPORT
							: WorkflowObject.Type.COMP_PLAN;
				}

				if (workflowObjectType == WorkflowObject.Type.WEB_REPORT) {
					int reportID = Integer.parseInt(objectId);
					if (!this.reportingManager.isViewableReport(reportID)) {
						return "redirect:/inquiries/index.html";
					}
				}

				MultipartFile attachment = cmd.getAttachment();

				try {
					if (!this.workflowManager.inquire(objectId, workflowObjectType, cmd.getCategory(), attachment,
							cmd.getComment())) {
						if (attachment.getSize() < 1L) {
							request.getSession().setAttribute("msgKey", "error.inquiry.empty.attachment");
						} else {
							request.getSession().setAttribute("msgKey", "error.inquiry.create.attachment");
						}
					}
				} catch (Exception e) {
					request.getSession().setAttribute("msgKey", e.getMessage());
				}
			}

			return "redirect:/inquiries/index.html";
		} else {
			throw new IllegalArgumentException();
		}
	}

	@RequestMapping({ "/inquiries/assign.do" })
	public String assign(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.assign(inquiryId);
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/unassign.do" })
	public String unassign(@ModelAttribute("command") InquiryActionCommand cmd, ModelMap model,
			HttpServletRequest request) {
		int inquiryId = cmd.getId();

		try {
			WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
			InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
			if (context.canView() && this.isTokenValid(cmd)) {
				this.workflowManager.unassign(inquiryId);
			}

			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		} catch (DatabaseConcurrencyException e) {
			request.getSession().setAttribute("msgKey", e.getMessage());
			if (this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
				model.addAttribute("id", inquiryId);
				return "redirect:/inquiries/view.do";
			}
		}

		return "redirect:/inquiries/index.html";
	}

	@RequestMapping({ "/inquiries/view.do" })
	public String view(@RequestParam(value = "id", required = false, defaultValue = "-1") int inquiryId,
			@RequestParam(value = "subtype", required = false, defaultValue = "-1") int subType,
			@RequestParam(value = "status", required = false, defaultValue = "-1") int status, ModelMap model,
			HttpServletRequest request) {
		String token = (String) request.getSession().getAttribute("token");
		if (token != null && token.equals(UserAccount.getCurrent().getToken())) {
			if (inquiryId == -1) {
				return "redirect:/inquiries/index.html";
			} else {
				try {
					WorkflowInquiry inquiry = this.workflowManager.getInquiry(inquiryId);
					InquiryContext context = this.workflowManager.getInquiryContext(inquiry);
					if (context.canView()) {
						inquiry.setToken(UserAccount.getCurrent().getToken());
						model.addAttribute("inquiry", inquiry);
						model.addAttribute("context", context);
						model.addAttribute("inactive", this.workflowManager.isInactive(inquiryId));
						model.addAttribute("hasInquiryTree",
								this.workflowManager.hasInquiryTree(Integer.toString(inquiryId)));
						model.addAttribute("defaultCategories", this.workflowManager.getDefaultCategories());
						model.addAttribute("categories", this.workflowManager.getUserDefinedCategories());
						model.addAttribute("comments", this.workflowManager.getComments(inquiryId));
						model.addAttribute("fileNames", this.workflowManager.getAttachments(inquiryId));
						model.addAttribute("subtype", subType);
						model.addAttribute("status", status);
						String listType = request.getParameter("type");
						if (listType == null && !this.isRequestReferredFromURL(request, "/messages/")) {
							listType = (String) request.getSession().getAttribute("type");
						}

						MessageNavigation.SubType st = MessageNavigation.SubType.CREATED;
						if (subType == MessageNavigation.SubType.ASSIGNED.ordinal()) {
							st = MessageNavigation.SubType.ASSIGNED;
						} else if (subType == MessageNavigation.SubType.LOG.ordinal()) {
							st = MessageNavigation.SubType.LOG;
						} else if (subType == MessageNavigation.SubType.UNASSIGNED.ordinal()) {
							st = MessageNavigation.SubType.UNASSIGNED;
						}

						if (this.isRequestReferredFromURL(request, "/inquiries/")
								&& !this.isRequestReferredFromURL(request, "/inquiries/view.do")) {
							model.addAttribute("navMsg", this.navigationManager.getInquiryNavigationMessages(inquiryId,
									inquiry.getStatus().ordinal(), Message.Category.INQUIRY_OPEN, st, status));
							request.getSession().setAttribute("type", MessageNavigation.ListType.INQUIRY.toString());
						} else if (listType != null && listType.equals(MessageNavigation.ListType.INQUIRY.toString())) {
							model.addAttribute("navMsg", this.navigationManager.getInquiryNavigationMessages(inquiryId,
									inquiry.getStatus().ordinal(), Message.Category.INQUIRY_OPEN, st, status));
							request.getSession().setAttribute("type", MessageNavigation.ListType.INQUIRY.toString());
						} else {
							model.addAttribute("navMsg", this.navigationManager.getNavigationMessages(inquiryId,
									Message.Category.INQUIRY_OPEN, MessageNavigation.ListType.ALL));
							request.getSession().removeAttribute("type");
						}

						Object error = request.getSession().getAttribute("msgKey");
						if (error != null) {
							model.addAttribute("msgKey", error);
							request.getSession().removeAttribute("msgKey");
						}
					}

					return "inquiries/view";
				} catch (DatabaseConcurrencyException e) {
					model.addAttribute("msgKey", e.getMessage());
					request.getSession().removeAttribute("msgKey");
					return "inquiries/view";
				}
			}
		} else {
			return "inquiries/view";
		}
	}

	private void streamThumbnail(ByteArrayOutputStream original, OutputStream outputStream) throws IOException {
		byte[] originalBytes = original.toByteArray();
		InputStream stream = new ByteArrayInputStream(originalBytes);
		BufferedImage image = ImageIO.read(stream);
		double width = image.getWidth();
		double height = image.getHeight();
		if (width <= 160.0F && height <= 160.0F) {
			outputStream.write(originalBytes);
		} else {
			double ratio = width / height;
			int thumbHeight = (int) Math.round(160.0F / Math.max(ratio, 1.0F));
			int thumbWidth = (int) Math.round(160.0F * Math.min(ratio, 1.0F));
			BufferedImage thumbnail = new BufferedImage(thumbWidth, thumbHeight, 2);
			Image temp = image.getScaledInstance(thumbWidth, thumbHeight, 2);
			thumbnail.getGraphics().drawImage(temp, 0, 0, (ImageObserver) null);
			ImageIO.write(thumbnail, "png", outputStream);
		}

	}

	private boolean isRequestReferredFromURL(HttpServletRequest request, String url) {
		String referrer = request.getHeader("referer");
		return referrer != null && referrer.contains(url);
	}
}
