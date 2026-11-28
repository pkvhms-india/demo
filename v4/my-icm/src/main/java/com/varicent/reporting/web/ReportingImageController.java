package com.varicent.reporting.web;

import java.io.IOException;

import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.support.StringMultipartFileEditor;

import com.varicent.reporting.domain.Image;
import com.varicent.reporting.service.ReportingManager;

@Controller
public class ReportingImageController {
	private final ReportingManager reportingManager;

	@Autowired
	public ReportingImageController(ReportingManager reportingManager) {
		this.reportingManager = reportingManager;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringMultipartFileEditor());
	}

	@RequestMapping({ "/reporting/showImage.do", "/bpm/showImage.do" })
	public void streamImage(@RequestParam("reportId") int reportId, @RequestParam("imageId") int imageId,
			HttpServletResponse response) throws IOException {
		Image image = this.reportingManager.getImage(reportId, imageId);
		if (image != null) {
			response.setContentType(image.getMimeType());
			FileCopyUtils.copy(image.getBytes(), response.getOutputStream());
		}

	}
}
