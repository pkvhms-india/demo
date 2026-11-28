package com.varicent.reporting.web;

import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.xml.stream.XMLStreamException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.i18n.Messages;
import com.varicent.core.util.HttpRequestUtils;
import com.varicent.reporting.domain.DataGridMetaData;
import com.varicent.reporting.domain.DataGridPage;
import com.varicent.reporting.service.ReportingManager;

@RestController
public class ReportingRestController {
	private ReportingManager reportingManager;
	private Messages messages;
	static String SpringDefaultURIEncoding = "ISO-8859-1";

	@Autowired
	public void setReportingManager(ReportingManager reportingManager) {
		this.reportingManager = reportingManager;
	}

	@Autowired
	public void setMessages(Messages messages) {
		this.messages = messages;
	}

	@RequestMapping(value = { "/V1/report/{reportid}" }, method = { RequestMethod.GET })
	@ResponseBody
	public DataGridMetaData[] getReportMetaData(@PathVariable("reportid") int reportid,
			@RequestParam String[] gridNames,
			@RequestParam(required = false, defaultValue = "") String[] parameterNames,
			@RequestParam(required = false, defaultValue = "") String[] parameterValues,
			@RequestParam(required = false, defaultValue = "-1") int bpmTokenId,
			@RequestParam(required = false, defaultValue = "") String[] gridLayoutIds, HttpServletRequest request) {
		try {
			Map<String, Object> parameters = new HashMap();

			for (int i = 0; i < parameterNames.length; ++i) {
				parameters.put(recodeURI(parameterNames[i]), recodeURI(parameterValues[i]));
			}

			for (int i = 0; i < gridNames.length; ++i) {
				gridNames[i] = recodeURI(gridNames[i]);
			}

			DataGridMetaData[] returnValue = this.reportingManager.getReportMetadata(reportid, bpmTokenId, gridNames,
					gridLayoutIds, parameters);
			return returnValue;
		} catch (XMLStreamException var10) {
			return null;
		} catch (ReportOverLimitException var11) {
			return null;
		}
	}

	@RequestMapping(value = { "/V1/report/{reportid}/datagrid/{gridname}" }, method = { RequestMethod.GET })
	@ResponseBody
	public DataGridMetaData getGridMetaData(@PathVariable("reportid") int reportid,
			@PathVariable("gridname") String gridname,
			@RequestParam(required = false, defaultValue = "") String[] parameterNames,
			@RequestParam(required = false, defaultValue = "") String[] parameterValues, HttpServletRequest request) {
		try {
			Map<String, Object> parameters = new HashMap();

			for (int i = 0; i < parameterNames.length; ++i) {
				parameters.put(recodeURI(parameterNames[i]), recodeURI(parameterValues[i]));
			}

			DataGridMetaData returnValue = this.reportingManager.getGridMetadata(reportid, gridname, parameters);
			return returnValue;
		} catch (XMLStreamException var8) {
			return null;
		} catch (ReportOverLimitException var9) {
			return null;
		}
	}

	@RequestMapping(value = { "/V1/report/{reportid}/datagrid/{gridname}/data" }, method = { RequestMethod.GET })
	@ResponseBody
	public DataGridPage getItemsOnPage(@PathVariable("reportid") int reportid,
			@PathVariable("gridname") String gridname, @RequestParam int pageNumber, @RequestParam int pageSize,
			@RequestParam String sortcolumn, @RequestParam String sortdirection,
			@RequestParam(required = false, defaultValue = "-1") int bpmTokenId,
			@RequestParam(required = false, defaultValue = "-1") int bpmWorkflowId,
			@RequestParam(required = false, defaultValue = "") String[] parameterNames,
			@RequestParam(required = false, defaultValue = "") String[] parameterValues, HttpServletRequest request) {
		try {
			boolean sortDesc = false;
			if (sortdirection.toLowerCase().equals("asc")) {
				sortDesc = true;
			}

			if (sortcolumn != null && sortcolumn.equals("null")) {
				sortcolumn = null;
			}

			Map<Integer, Integer> workflowMap = HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request);
			Map<String, Object> parameters = new HashMap();

			for (int i = 0; i < parameterNames.length; ++i) {
				parameters.put(recodeURI(parameterNames[i]), recodeURI(parameterValues[i]));
			}

			return this.reportingManager.getPageData(reportid, gridname, pageNumber, pageSize, sortcolumn, sortDesc,
					bpmTokenId, bpmWorkflowId, workflowMap, parameters);
		} catch (ReportOverLimitException var16) {
			return new DataGridPage(this.messages.getMessage(Messages.Key.REPORTING_ERROR_OVER_LIMIT));
		} catch (XMLStreamException var17) {
			return null;
		}
	}

	static String recodeURI(String str) {
		try {
			return new String(str.getBytes(SpringDefaultURIEncoding), "UTF-8");
		} catch (UnsupportedEncodingException var2) {
			return str;
		}
	}
}
