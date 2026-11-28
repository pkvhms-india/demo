package com.varicent.reporting.dao;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.stream.XMLStreamException;

import org.jdom.Document;
import org.jdom.JDOMException;

import com.varicent.BPM.domain.BPMTokenParameter;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.exceptions.BadReportParameterException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.MissingReportParameterException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.exceptions.ReportTooBigException;
import com.varicent.core.i18n.Message;
import com.varicent.reporting.dao.jdbc.DataGridInputRule;
import com.varicent.reporting.domain.DataGridMetaData;
import com.varicent.reporting.domain.DataGridPage;
import com.varicent.reporting.domain.Image;
import com.varicent.reporting.domain.Rendering;
import com.varicent.reporting.domain.ReportData;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.domain.WebReportName;
import com.varicent.reporting.domain.WebReportTableEdit;
import com.varicent.reporting.web.ReportingCommand;

public interface ReportingDao {
	Image getImage(int var1, int var2);

	List<Image> getImages(int var1);

	List<WebReportName> getViewableReports();

	List<String> getAllPayeeID();

	List<String> getPayeeIDReferencedPort();

	boolean isViewableReport(int var1);

	boolean isViewableReport(int var1, String var2);

	String getAction(int var1);

	String getReportName(int var1);

	Rendering getRenderingReport(int var1, Map<String, Object> var2, Map<Integer, Integer> var3,
			HashMap<String, Boolean> var4, HashMap<String, Boolean> var5, int var6, ReportingCommand var7, int var8,
			Boolean var9, Boolean var10) throws XMLStreamException, MissingReportParameterException,
			BadReportParameterException, InvalidWebReportException, ReportTooBigException, Exception;

	Document getExpandedXml(int var1, Map<String, Object> var2, Map<Integer, Integer> var3, ReportingCommand var4,
			HashMap<String, Boolean> var5, int var6, int var7, boolean var8)
			throws XMLStreamException, MissingReportParameterException, BadReportParameterException,
			InvalidWebReportException, ReportOverLimitException, JDOMException, IOException, IllegalValueException;

	Scope getScopeForParameter(int var1, Map<String, Object> var2, Map<Integer, Integer> var3, ReportingCommand var4,
			HashMap<String, Boolean> var5, int var6) throws ReportOverLimitException, IllegalValueException;

	List<SelectOption> getFiltered(int var1, String[] var2, String[] var3, String var4, String var5, String var6,
			String var7, String var8, String var9, boolean var10, boolean var11)
			throws XMLStreamException, ReportOverLimitException;

	List<SelectOption> searchField(int var1, String var2, String var3, String var4, Map<String, Object> var5,
			boolean var6) throws XMLStreamException, ReportOverLimitException;

	int getEditId(String var1, String var2, String var3, int var4);

	HashMap<Integer, WebReportTableEdit> getTableEditMap(int var1);

	List<DataGridInputRule> getValidationRules(int var1);

	boolean BPMParameterInitiated(String var1, int var2, String var3);

	BPMTokenParameter[] getTokenParameters(int var1);

	ReportData getReportDataItemBySourceName(int var1, String var2, String var3) throws Exception;

	DataGridMetaData getGridMetadata(int var1, String var2, Map<String, Object> var3)
			throws XMLStreamException, ReportOverLimitException;

	DataGridPage getGridRows(int var1, String var2, int var3, int var4, String var5, Boolean var6, boolean var7,
			int var8, Map<Integer, Integer> var9, Map<String, Object> var10)
			throws XMLStreamException, ReportOverLimitException;

	Message runInsertsAndUpdatesInSingleRevisionBlock(List<InsertDefinition> var1, List<UpdateDefinition> var2,
			int[] var3, boolean var4) throws DataSubmitException;

	DataGridMetaData[] getReportMetadata(int var1, HashMap<String, Boolean> var2, String[] var3,
			Map<String, Object> var4) throws XMLStreamException, ReportOverLimitException;
}
