package com.varicent.reporting.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.stream.XMLStreamException;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.jdom.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.varicent.BPM.dao.BPMDao;
import com.varicent.BPM.domain.BPMToken;
import com.varicent.common.config.dao.ConfigDao;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.exceptions.BadReportParameterException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.MissingReportParameterException;
import com.varicent.core.exceptions.ParameterTooBigException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.exceptions.ReportTooBigException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.reporting.dao.ReportingDao;
import com.varicent.reporting.domain.DataGridMetaData;
import com.varicent.reporting.domain.DataGridPage;
import com.varicent.reporting.domain.Image;
import com.varicent.reporting.domain.Rendering;
import com.varicent.reporting.domain.ReportData;
import com.varicent.reporting.domain.ReportingConfigProperties;
import com.varicent.reporting.domain.WebReportName;
import com.varicent.reporting.domain.exceptions.ExpandXmlException;
import com.varicent.reporting.web.ReportingCommand;
import com.varicent.security.domain.UserAccount;

@Service("reportingManager")
@Transactional(readOnly = true)
public class ReportingManagerImpl implements ReportingManager {
	private final ReportingDao reportingDao;
	private final BPMDao bpmDao;
	private final ConfigDao configDao;
	private final Messages messages;

	@Autowired
	public ReportingManagerImpl(ReportingDao reportingDao, BPMDao bpmDao, ConfigDao configDao, Messages messages) {
		this.reportingDao = reportingDao;
		this.bpmDao = bpmDao;
		this.configDao = configDao;
		this.messages = messages;
	}

	@Override
	public Image getImage(int reportId, int imageId) {
		return this.reportingDao.getImage(reportId, imageId);
	}

	@Override
	public List<Image> getImages(int reportId) {
		return !this.reportingDao.isViewableReport(reportId) && !this.bpmDao.isViewableReport(reportId)
				? Collections.emptyList()
				: this.reportingDao.getImages(reportId);
	}

	@Override
	public Rendering getRendering(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, HashMap<String, Boolean> isViewableMap,
			HashMap<String, Boolean> isEditableMap, int bpmFormID, ReportingCommand cmd, int tokenID,
			Boolean retrieveBPMParameters) {
		try {
			Boolean enablePendingWorkflow = this.configDao.getBooleanValue(ConfigDao.Key.ENABLE_PENDING_WORKFLOW)
					&& bpmFormID > 0;
			return this.reportingDao.getRenderingReport(reportId, params, visibleTabIdWorkflowObjectIdMap,
					isViewableMap, isEditableMap, bpmFormID, cmd, tokenID, retrieveBPMParameters,
					enablePendingWorkflow);
		} catch (Throwable e) {
			this.LogError(reportId, e);
			Rendering errorRendering = this.getFailedRenderingContent(e);
			if (errorRendering != null) {
				return errorRendering;
			} else {
				throw new RuntimeException(e);
			}
		}
	}

	@Override
	public DataGridPage getPageData(int reportId, String gridname, int pageNumber, int pageSize, String sortColumn,
			boolean sortDesc, int bpmTokenId, int bpmWorkflowId, Map<Integer, Integer> workflowMap,
			Map<String, Object> parameters) throws ReportOverLimitException, XMLStreamException {
		int bpmFormId = 0;
		if (bpmTokenId > 0) {
			BPMToken token = this.bpmDao.getToken(bpmTokenId);
			bpmFormId = token == null ? -1 : token.getFormID();
		} else if (bpmWorkflowId > 0) {
			try {
				bpmFormId = this.bpmDao.getUninitiatedFormID(bpmWorkflowId, UserAccount.getCurrent().getPayeeId(),
						false);
			} catch (DatabaseConcurrencyException var13) {
				bpmFormId = 0;
			}
		}

		boolean enablePendingWorkflow = this.configDao.getBooleanValue(ConfigDao.Key.ENABLE_PENDING_WORKFLOW)
				&& bpmFormId > 0;
		return this.reportingDao.getGridRows(reportId, gridname, (pageNumber - 1) * pageSize + 1, pageSize, sortColumn,
				sortDesc, enablePendingWorkflow, bpmFormId, workflowMap, parameters);
	}

	@Override
	public ReportData getReportDataItemBySourceName(int reportId, String sourceName, String userID) {
		try {
			return this.reportingDao.getReportDataItemBySourceName(reportId, sourceName, userID);
		} catch (Throwable e) {
			this.LogError(reportId, e);
			ReportData reportData = new ReportData();
			Rendering errorRendering = this.getFailedRenderingContent(e);
			if (errorRendering != null) {
				reportData.errorMessage = errorRendering.getMessage();
				return reportData;
			} else {
				throw new RuntimeException(e);
			}
		}
	}

	private void LogError(int reportId, Throwable cause) {
		Authentication auth = null;
		String loggedInUser = null;
		String reportName = null;
		String msg = "";
		String newLine = System.getProperty("line.separator");
		if (ReportingConfigProperties.getExceptionShowReportInfo()) {
			auth = SecurityContextHolder.getContext().getAuthentication();
			loggedInUser = auth.getName();
			reportName = this.reportingDao.getReportName(reportId);
			msg = String.format("Web Report: %s; User: %s;%s", reportName, loggedInUser, newLine);
		}

		if (cause instanceof ReportOverLimitException) {
			ReportOverLimitException e = (ReportOverLimitException) cause;
			if (e.hasSourceRowCounts()) {
				msg = msg + this.messages.getMessage(Messages.Key.REPORTING_ERROR_OVER_LIMIT_LOG,
						"WEB-INF\\reporting.properties") + StringUtils.repeat(newLine, 2);
				msg = msg + this.messages.getMessage(Messages.Key.REPORTING_ERROR_OVER_LIMIT_LOG_REPORT_NAME,
						this.reportingDao.getReportName(e.getReportID())) + newLine;
				Map<String, Integer> sourceRowCounts = e.getSourceRowCounts();

				for (String key : sourceRowCounts.keySet()) {
					msg = msg + String.format("%s, %s" + newLine,
							this.messages.getMessage(Messages.Key.REPORTING_ERROR_OVER_LIMIT_LOG_SOURCE, key),
							this.messages.getMessage(Messages.Key.REPORTING_ERROR_OVER_LIMIT_LOG_ROWS,
									sourceRowCounts.get(key)));
				}
			}
		}

		if (msg != null && !StringUtils.isEmpty(msg)) {
			Logger log = Logger.getLogger(ReportingManagerImpl.class);
			log.error(msg, cause);
		}

	}

	@Override
	public Rendering getFailedRenderingContent(Throwable cause) {
		Message msg = null;
		if (cause instanceof MissingReportParameterException) {
			MissingReportParameterException ex = (MissingReportParameterException) cause;
			msg = new Message(false, Messages.Key.REPORTING_ERROR_MISSING_PARAMETER, new Object[] { ex.getName() });
		} else if (cause instanceof BadReportParameterException) {
			BadReportParameterException ex = (BadReportParameterException) cause;
			msg = new Message(false, Messages.Key.REPORTING_ERROR_BAD_PARAMETER,
					new Object[] { ex.getName(), ex.getFormatStyle() });
		} else if (cause instanceof ParameterTooBigException) {
			ParameterTooBigException ex = (ParameterTooBigException) cause;
			msg = new Message(false, Messages.Key.REPORTING_ERROR_PARAMETER_TOO_LARGE, new Object[] { ex.getName() });
		} else if (cause instanceof InvalidWebReportException) {
			msg = new Message(false, Messages.Key.REPORTING_ERROR_MISSING_DEPENDENCY, new Object[0]);
		} else if (!(cause instanceof OutOfMemoryError) && !(cause instanceof ReportTooBigException)) {
			if (cause instanceof ReportOverLimitException) {
				msg = new Message(false, Messages.Key.REPORTING_ERROR_OVER_LIMIT, new Object[0]);
			} else if (cause instanceof DataSubmitException) {
				msg = ((DataSubmitException) cause).getMessageObject();
			} else {
				if (!(cause instanceof DeadlockLoserDataAccessException)) {
					return null;
				}

				msg = new Message(false, Messages.Key.WEBREPORT_ERROR_MODIFICATIONINPROGRESS, new Object[0]);
			}
		} else {
			msg = new Message(false, Messages.Key.REPORTING_ERROR_TOO_BIG, new Object[0]);
		}

		return Rendering.error(msg);
	}

	@Override
	public Document getExpandedXml(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, ReportingCommand cmd, boolean forBPM, int bpmFormID)
			throws ExpandXmlException {
		return this.getExpandedXml(reportId, params, visibleTabIdWorkflowObjectIdMap, cmd, forBPM, new HashMap(),
				bpmFormID, -1, true);
	}

	@Override
	public Document getExpandedXml(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, ReportingCommand cmd, boolean forBPM,
			HashMap<String, Boolean> isViewableMap, int bpmFormID, int tokenID) throws ExpandXmlException {
		return this.getExpandedXml(reportId, params, visibleTabIdWorkflowObjectIdMap, cmd, forBPM, isViewableMap,
				bpmFormID, tokenID, false);
	}

	@Override
	public Document getExpandedXml(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, ReportingCommand cmd, boolean forBPM,
			HashMap<String, Boolean> isViewableMap, int bpmFormID, int tokenID, boolean forExport)
			throws ExpandXmlException {
		if (forBPM) {
			if (!this.bpmDao.isViewableReport(reportId)) {
				return null;
			}
		} else if (!this.reportingDao.isViewableReport(reportId)) {
			return null;
		}

		try {
			return this.reportingDao.getExpandedXml(reportId, params, visibleTabIdWorkflowObjectIdMap, cmd,
					isViewableMap, bpmFormID, tokenID, forExport);
		} catch (Throwable var12) {
			this.LogError(reportId, var12);
			Rendering errorPage = this.getFailedRenderingContent(var12);
			if (errorPage == null && !(var12.getCause() instanceof ReportOverLimitException)) {
				throw new RuntimeException(var12);
			} else {
				throw new ExpandXmlException(var12, errorPage);
			}
		}
	}

	@Override
	public List<WebReportName> getViewableReports() {
		return this.reportingDao.getViewableReports();
	}

	@Override
	public String getReportName(int reportID) {
		return this.reportingDao.getReportName(reportID);
	}

	@Override
	public List<String> getAllPayeeID() {
		return this.reportingDao.getAllPayeeID();
	}

	@Override
	public List<String> getPayeeIDReferencedPort() {
		return this.reportingDao.getPayeeIDReferencedPort();
	}

	@Override
	public boolean isViewableReport(int reportID) {
		return this.reportingDao.isViewableReport(reportID);
	}

	@Override
	public List<SelectOption> getFiltered(int reportId, String[] restrictParams, String[] restrictValues,
			String sourceTable, String sourceIDColumn, String sourceNameColumn, String targetPL, String sortCol,
			String sortDescending, boolean enablePendingWorkflow, boolean includeStatus)
			throws XMLStreamException, ReportOverLimitException {
		return this.reportingDao.getFiltered(reportId, restrictParams, restrictValues, sourceTable, sourceIDColumn,
				sourceNameColumn, targetPL, sortCol, sortDescending, enablePendingWorkflow, includeStatus);
	}

	@Override
	public List<SelectOption> searchField(int reportId, String searchString, String sourceTable,
			String sourceNameColumn, Map<String, Object> params, boolean enablePendingWorkflow)
			throws XMLStreamException, ReportOverLimitException {
		return this.reportingDao.searchField(reportId, searchString, sourceTable, sourceNameColumn, params,
				enablePendingWorkflow);
	}

	@Override
	public DataGridMetaData[] getReportMetadata(int reportid, int bpmTokenId, String[] gridNames,
			String[] gridLayoutIds, Map<String, Object> parameters)
			throws XMLStreamException, ReportOverLimitException {
		HashMap<String, Boolean> isLayoutEditableMap = new HashMap();
		if (bpmTokenId > 0) {
			BPMToken token = this.bpmDao.getToken(bpmTokenId);
			int nodeID = token.getNodeID();
			isLayoutEditableMap = this.bpmDao.getActionNodeLayoutEditabilityMap(nodeID);
		}

		HashMap<String, Boolean> isGridEditableMap = new HashMap();

		for (int i = 0; i < gridNames.length; ++i) {
			Boolean value = true;
			if (isLayoutEditableMap.containsKey(gridLayoutIds[i])) {
				value = isLayoutEditableMap.get(gridLayoutIds[i]);
			}

			isGridEditableMap.put(gridNames[i], value);
		}

		return this.reportingDao.getReportMetadata(reportid, isGridEditableMap, gridNames, parameters);
	}

	@Override
	public DataGridMetaData getGridMetadata(int reportId, String gridName, Map<String, Object> parameters)
			throws XMLStreamException, ReportOverLimitException {
		return this.reportingDao.getGridMetadata(reportId, gridName, parameters);
	}
}
