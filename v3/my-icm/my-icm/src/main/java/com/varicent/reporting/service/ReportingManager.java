package com.varicent.reporting.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.stream.XMLStreamException;

import org.jdom.Document;

import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.DataGridMetaData;
import com.varicent.reporting.domain.DataGridPage;
import com.varicent.reporting.domain.Image;
import com.varicent.reporting.domain.Rendering;
import com.varicent.reporting.domain.ReportData;
import com.varicent.reporting.domain.WebReportName;
import com.varicent.reporting.domain.exceptions.ExpandXmlException;
import com.varicent.reporting.web.ReportingCommand;

public interface ReportingManager {
	String INPUT_ROW_PREFIX = "IR_";
	String LINK_PARAM_PREFIX = "L_";
	String POST_PARAM_PREFIX = "P_";
	String DATA_EDIT_PREFIX = "DE_";
	String DATA_EDITED = "Edited_";
	String SIGNATURE_IDS = "SIGNATURE_IDS";
	String SIGNATURE_ID = "SIG_ID_";
	String SIGNATURE_STATUS = "SIG_STATUS_";
	String RENDER_XML_NAMESPACE = "http://varicent.com/WebReport/RenderXml";

	Image getImage(int var1, int var2);

	List<Image> getImages(int var1);

	Rendering getRendering(int var1, Map<String, Object> var2, Map<Integer, Integer> var3,
			HashMap<String, Boolean> var4, HashMap<String, Boolean> var5, int var6, ReportingCommand var7, int var8,
			Boolean var9);

	ReportData getReportDataItemBySourceName(int var1, String var2, String var3);

	Document getExpandedXml(int var1, Map<String, Object> var2, Map<Integer, Integer> var3, ReportingCommand var4,
			boolean var5, int var6) throws ExpandXmlException;

	Document getExpandedXml(int var1, Map<String, Object> var2, Map<Integer, Integer> var3, ReportingCommand var4,
			boolean var5, HashMap<String, Boolean> var6, int var7, int var8) throws ExpandXmlException;

	Document getExpandedXml(int var1, Map<String, Object> var2, Map<Integer, Integer> var3, ReportingCommand var4,
			boolean var5, HashMap<String, Boolean> var6, int var7, int var8, boolean var9) throws ExpandXmlException;

	Rendering getFailedRenderingContent(Throwable var1);

	List<WebReportName> getViewableReports();

	String getReportName(int var1);

	DataGridPage getPageData(int var1, String var2, int var3, int var4, String var5, boolean var6, int var7, int var8,
			Map<Integer, Integer> var9, Map<String, Object> var10) throws ReportOverLimitException, XMLStreamException;

	List<String> getAllPayeeID();

	List<String> getPayeeIDReferencedPort();

	boolean isViewableReport(int var1);

	List<SelectOption> getFiltered(int var1, String[] var2, String[] var3, String var4, String var5, String var6,
			String var7, String var8, String var9, boolean var10, boolean var11)
			throws XMLStreamException, ReportOverLimitException;

	List<SelectOption> searchField(int var1, String var2, String var3, String var4, Map<String, Object> var5,
			boolean var6) throws XMLStreamException, ReportOverLimitException;

	DataGridMetaData getGridMetadata(int var1, String var2, Map<String, Object> var3)
			throws XMLStreamException, ReportOverLimitException;

	DataGridMetaData[] getReportMetadata(int var1, int var2, String[] var3, String[] var4, Map<String, Object> var5)
			throws XMLStreamException, ReportOverLimitException;
}
