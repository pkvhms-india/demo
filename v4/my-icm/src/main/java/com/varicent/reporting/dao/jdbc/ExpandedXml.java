package com.varicent.reporting.dao.jdbc;

import java.io.IOException;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import javax.sql.DataSource;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamWriter;

import org.apache.commons.lang.StringUtils;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.util.Assert;
import org.springframework.web.context.ContextLoader;

import com.varicent.BPM.domain.BPMTokenParameter;
import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.dataStore.DataStoreDao;
import com.varicent.common.port.dao.PortDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.time.dao.TimeDao;
import com.varicent.common.ui.dao.PickListDao;
import com.varicent.core.Constants;
import com.varicent.core.exceptions.BadReportParameterException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.MissingReportParameterException;
import com.varicent.core.exceptions.ParameterTooBigException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.i18n.FusionMapStrings1;
import com.varicent.core.i18n.FusionMapStrings2;
import com.varicent.core.i18n.FusionMapStrings3;
import com.varicent.core.i18n.FusionMapStrings4;
import com.varicent.core.i18n.FusionMapStrings5;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.math.expressions.JavascriptUtil;
import com.varicent.core.text.Parse;
import com.varicent.core.util.Validation;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.reporting.dao.ReportingDao;
import com.varicent.reporting.dao.Expander.BaseExpander;
import com.varicent.reporting.dao.Expander.CSSExpander;
import com.varicent.reporting.dao.Expander.DataGridExpander;
import com.varicent.reporting.dao.Expander.DateScalarExpander;
import com.varicent.reporting.dao.Expander.DocumentLinkExpander;
import com.varicent.reporting.dao.Expander.FixedGridExpander;
import com.varicent.reporting.dao.Expander.FusionDisplayExpander;
import com.varicent.reporting.dao.Expander.HtmlSnippetExpander;
import com.varicent.reporting.dao.Expander.ImageDisplayExpander;
import com.varicent.reporting.dao.Expander.NumericScalarExpander;
import com.varicent.reporting.dao.Expander.PickListExpander;
import com.varicent.reporting.dao.Expander.QuickTextExpander;
import com.varicent.reporting.dao.Expander.SignatureControlExpander;
import com.varicent.reporting.dao.Expander.SubmitButtonExpander;
import com.varicent.reporting.dao.Expander.TextControlExpander;
import com.varicent.reporting.dao.Expander.TextScalarExpander;
import com.varicent.reporting.dao.Expander.WorkflowLinkExpander;
import com.varicent.reporting.domain.CustomWriter;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.domain.WebReportTableEdit;
import com.varicent.reporting.domain.XMLStreamWriterDecorator;
import com.varicent.reporting.web.ReportingCommand;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;

public class ExpandedXml extends Reader {
	private static final String NUMERIC_FORMAT = "12.34 or -12.34";
	private static final String DATE_FORMAT = "mm-dd-yyyy";
	private static final Locale[] SUPPORTED_LOCALES;
	private XMLStreamReader streamReader;
	private XMLStreamWriter xmlStreamWriter;
	private CustomWriter writer;
	private BaseExpander currentExpander;
	private Scope scope;
	private String styles;
	private Map<String, Object> params;
	private StringBuilder builder;
	private final DataSource ds;
	private final TimeDao timeDao;
	private final PortDao portDao;
	private final DataStoreDao dataStoreDao;
	private final ReportingDao reportingDao;
	private final SchemaDao schemaDao;
	private final PickListDao picklistDao;
	private final ConcurrencyDao concurrencyDao;
	private final Messages messages;
	private final CustomizeDao customizeDao;
	private final FusionMapStrings1 fusion1;
	private final FusionMapStrings2 fusion2;
	private final FusionMapStrings3 fusion3;
	private final FusionMapStrings4 fusion4;
	private final FusionMapStrings5 fusion5;
	private boolean retrieveBPMParameters;
	private boolean includeStyles;
	private boolean includePdfOptions;
	private boolean isError;
	private Message errorMessage;
	private HashMap<String, List<RowFormInsert>> tableInsertListMap;
	private HashMap<String, List<DataFieldEdit>> tableEditListMap;
	private ReportingCommand command;
	private int datagridid;
	private ArrayList<Integer> evalDataGridIds;
	private String javascript;
	private HashMap<String, String> computedRowResultNameMap;
	private HashMap<String, Map<String, String>> columnNameDisplayNameMapping;
	private int bpmTokenID;
	private boolean forParameterGeneration;

	public ExpandedXml(Reader xml, int reportID, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, DataSource ds, CustomizeDao customizeDao,
			TimeDao timeDao, PortDao portDao, ReportingDao reportingDao, WorkflowDao workflowDao,
			DataStoreDao dataStoreDao, SchemaDao schemaDao, PickListDao picklistDao, ConcurrencyDao concurrencyDao,
			List<String> authorizedPayeeIds, boolean includeStyles, boolean includePdfOptions, boolean isError,
			HashMap<String, List<RowFormInsert>> tableInsertListMap,
			HashMap<String, List<DataFieldEdit>> tableEditListMap, HashMap<String, Boolean> viewableMap,
			HashMap<String, Boolean> editableMap, int bpmFormID, ReportingCommand cmd, Messages messages,
			FusionMapStrings1 fusion1, FusionMapStrings2 fusion2, FusionMapStrings3 fusion3, FusionMapStrings4 fusion4,
			FusionMapStrings5 fusion5, int tokenId, boolean retrieveBPM, boolean enablePendingWorkflow,
			boolean forParameterGeneration, boolean forExport, boolean inquiryEnabledForReport)
			throws MissingReportParameterException, BadReportParameterException, InvalidWebReportException,
			ReportOverLimitException, IllegalValueException {
		try {
			this.ds = ds;
			this.timeDao = timeDao;
			this.portDao = portDao;
			this.dataStoreDao = dataStoreDao;
			this.reportingDao = reportingDao;
			this.includeStyles = includeStyles;
			this.includePdfOptions = includePdfOptions;
			this.isError = isError;
			this.command = cmd;
			this.schemaDao = schemaDao;
			this.picklistDao = picklistDao;
			this.concurrencyDao = concurrencyDao;
			this.messages = messages;
			this.customizeDao = customizeDao;
			this.tableInsertListMap = tableInsertListMap;
			this.tableEditListMap = tableEditListMap;
			this.evalDataGridIds = new ArrayList();
			this.computedRowResultNameMap = new HashMap();
			this.columnNameDisplayNameMapping = new HashMap();
			XMLInputFactory factory = XMLInputFactory.newInstance();
			this.streamReader = factory.createXMLStreamReader(xml);
			XMLOutputFactory factory1 = XMLOutputFactory.newInstance();
			this.writer = new CustomWriter();
			this.xmlStreamWriter = new XMLStreamWriterDecorator(factory1.createXMLStreamWriter(this.writer));
			this.params = params;
			this.fusion1 = fusion1;
			this.fusion2 = fusion2;
			this.fusion3 = fusion3;
			this.fusion4 = fusion4;
			this.fusion5 = fusion5;
			this.retrieveBPMParameters = retrieveBPM;
			this.bpmTokenID = tokenId;
			this.forParameterGeneration = forParameterGeneration;
			this.currentExpander = null;
			this.builder = new StringBuilder();
			this.scope = new Scope(reportID);
			this.scope.setIgnorePagination(forExport);
			this.scope.setPermissionMaps(viewableMap, editableMap);
			this.scope.setInquiryEnabledForReport(inquiryEnabledForReport);
			this.scope.setLinkTabVerifier(new LinkTabVerifier(visibleTabIdWorkflowObjectIdMap,
					workflowDao.getWebReportIdWorkflowIdMap(), workflowDao.getWebFormIdWorkflowIdMap()));
			addSystemSources(this.scope, this.timeDao, this.reportingDao, bpmFormID,
					enablePendingWorkflow && bpmFormID > 0);
			this.datagridid = 0;
			this.initialize(this.xmlStreamWriter);
		} catch (XMLStreamException var39) {
			throw new InvalidWebReportException();
		}
	}

	private void initialize(XMLStreamWriter streamWriter) throws XMLStreamException, MissingReportParameterException,
			BadReportParameterException, InvalidWebReportException, ReportOverLimitException, IllegalValueException {
		streamWriter.writeStartDocument("utf-8", "1.0");
		streamWriter.writeStartElement("WebReport");
		streamWriter.writeAttribute("xmlns", "http://varicent.com/WebReport/RenderXml");
		this.streamReader.nextTag();
		this.streamReader.nextTag();
		HashSet<String> requiredMappedParams = new HashSet();
		this.errorMessage = initializeParameters(requiredMappedParams, this.streamReader, this.scope, this.params);
		if (this.retrieveBPMParameters) {
			this.retrieveParameterFromPreviousNode();
		}

		this.streamReader.nextTag();
		populateScope(this.scope, this.customizeDao, this.portDao, this.streamReader, this.command, this.ds,
				this.dataStoreDao, this.schemaDao, this.concurrencyDao, this.reportingDao, this.forParameterGeneration);

		for (String paramName : requiredMappedParams) {
			if (!this.scope.containsSource(paramName) || this.scope.isNull(paramName)
					|| this.paramValueEmpty(paramName)) {
				throw new MissingReportParameterException(paramName);
			}
		}

		if (this.includePdfOptions) {
			this.copyCurrentNode(streamWriter);
			streamWriter.flush();
			this.builder.append(this.writer.toString());
			this.writer.Reset();
		} else {
			while (this.streamReader.getEventType() != 2 || !this.streamReader.getLocalName().equals("PdfOptions")) {
				this.streamReader.next();
			}

			this.streamReader.nextTag();
		}

		if (this.includeStyles) {
			this.copyCurrentNode(streamWriter);
			streamWriter.flush();
			this.builder.append(this.writer.toString());
			this.writer.Reset();
		} else {
			while (this.streamReader.getEventType() != 2
					|| !this.streamReader.getLocalName().equals("StyleDefinitions")) {
				this.streamReader.next();
			}

			this.streamReader.nextTag();
		}

		CSSExpander cs = new CSSExpander(this.streamReader);
		this.styles = cs.getStyle();
		this.streamReader.nextTag();
		streamWriter.writeStartElement("XmlBody");
	}

	private void retrieveParameterFromPreviousNode() throws ReportOverLimitException, IllegalValueException {
		if (this.bpmTokenID > 0) {
			String bpmTable = "BPMPreviousParameter";
			BPMTokenParameter[] bpmTokenParameters = this.reportingDao.getTokenParameters(this.bpmTokenID);

			for (BPMTokenParameter parameter : bpmTokenParameters) {
				if (this.reportingDao.BPMParameterInitiated(bpmTable, this.bpmTokenID, parameter.getName())
						&& !isReservedName(parameter.getName()) && !this.params.containsKey(parameter)
						&& this.scope.getParameterNames().contains(parameter.getName())) {
					Scope.Type paramType = Scope.Type.valueOf(parameter.getParamType().toUpperCase());
					if (paramType.equals(Scope.Type.DATE)) {
						Date dateObject = Parse.date(parameter.getValue());
						this.scope.add(parameter.getName(), dateObject);
					} else if (paramType.equals(Scope.Type.DECIMAL)) {
						BigDecimal decimal = Parse.parseDecimal(parameter.getValue(), true);
						this.scope.add(parameter.getName(), decimal);
					} else if (paramType.equals(Scope.Type.STRING)) {
						this.scope.add(parameter.getName(), parameter.getValue());
					} else {
						Assert.state(false);
					}
				}
			}
		}

	}

	public static boolean isReservedName(String parameter) {
		Messages.Key[] systemSourceKeys = new Messages.Key[] { Messages.Key.WEBFORM_SYSTEMSOURCES_CURRENTDATE,
				Messages.Key.WEBFORM_SYSTEMSOURCES_WEBUSER, Messages.Key.WEBFORM_SYSTEMSOURCES_WORKFLOWFORMID,
				Messages.Key.WEBFORM_SYSTEMSOURCES_FORMINITIATOR };

		for (Messages.Key key : systemSourceKeys) {
			for (Locale locale : SUPPORTED_LOCALES) {
				try {
					String message = ContextLoader.getCurrentWebApplicationContext().getMessage(key.toString(),
							(Object[]) null, locale);
					if (message.equals(parameter)) {
						return true;
					}
				} catch (Exception var11) {
				}
			}
		}

		return false;
	}

	private boolean paramValueEmpty(String paramName) throws ReportOverLimitException {
		if (this.scope.getType(paramName) == Scope.Type.STRING && this.scope.getString(paramName).length() < 1) {
			return true;
		} else {
			return this.scope.getType(paramName) == Scope.Type.DATE
					&& this.scope.getDateTime(paramName).compareTo(Constants.MIN_DATE) < 0;
		}
	}

	public static void addSystemSources(Scope scope, TimeDao timeDao, ReportingDao reportingDao, int bpmFormID,
			boolean enablePendingWorkflow) {
		scope.add("WebUser_", UserAccount.getCurrent().getPayeeId());
		scope.add("Current Date", timeDao.getSystemDate());
		if (bpmFormID > 0) {
			scope.add("Workflow Form ID", String.valueOf(bpmFormID));
		} else {
			scope.add("Workflow Form ID", "");
		}

		scope.addCalendars(timeDao.getAllTimePeriods());
		scope.add("Pending Workflow Status", Boolean.toString(enablePendingWorkflow && bpmFormID > 0));
	}

	public static void addSystemSources(Scope scope, TimeDao timeDao, ReportingDao reportingDao, int bpmFormID,
			String payeeID) {
		addSystemSources(scope, timeDao, reportingDao, bpmFormID, false);
		scope.add("WebUser_", payeeID);
	}

	public static void populateScope(Scope scope, PortDao portDao, DataStoreDao dataStoreDao,
			ReportingDao reportingDao) {
		Map<String, Port> portMap = portDao.getPortMap();
		Map<Integer, SourceDefinition> dataStoreMap = dataStoreDao.getDataStoreMap();
		scope.addPorts(portMap);
		scope.addDataStores(dataStoreMap);

		for (WebReportTableEdit item : reportingDao.getTableEditMap(scope.getReportID()).values()) {
			scope.add(item);
		}

		for (DataGridInputRule inputRule : reportingDao.getValidationRules(scope.getReportID())) {
			scope.addInputRules(inputRule);
		}

	}

	public static void populateScope(Scope scope, CustomizeDao customizeDao, PortDao portDao,
			XMLStreamReader streamReader, ReportingCommand command, DataSource ds, DataStoreDao dataStoreDao,
			SchemaDao schemaDao, ConcurrencyDao concurrencyDao, ReportingDao reportingDao, boolean forParameter)
			throws XMLStreamException, ReportOverLimitException {
		populateScope(scope, portDao, dataStoreDao, reportingDao);
		streamReader.nextTag();

		for (; streamReader.getEventType() == 1; streamReader.nextTag()) {
			String actionName = streamReader.getLocalName();
			IAction action = null;
			streamReader.nextTag();
			boolean runAction = true;
			switch (ExpandedXml.Action.toAction(actionName)) {
			case STATICSCALARFILL:
				action = ActionFactory.getStaticScalarFill(streamReader);
				break;
			case COMPUTEAGGREGATE:
				action = ActionFactory.getComputeAggregate(streamReader, command);
				runAction = !forParameter;
				break;
			case COMPUTECOLUMN:
				action = ActionFactory.getComputeColumn(streamReader, command);
				runAction = !forParameter;
				break;
			case COMPUTESCALAR:
				action = ActionFactory.getComputeScalar(streamReader);
				break;
			case SCALARPARAMETER:
				action = ActionFactory.getScalarParameter(streamReader);
				break;
			case GROUPSCALARFETCH:
				action = ActionFactory.getGroupScalarFetch(schemaDao, concurrencyDao, streamReader, ds);
				break;
			case QUERYFETCH:
				action = ActionFactory.getQueryFetch(streamReader, ds, schemaDao, concurrencyDao);
				runAction = !forParameter;
				break;
			case QUERYSOURCEFETCH:
				action = ActionFactory.getQuerySourceFetch(customizeDao, streamReader, ds, command, schemaDao,
						concurrencyDao);
				runAction = !forParameter;
				break;
			case TRANSPOSE:
				action = ActionFactory.getTranspose(streamReader);
				runAction = !forParameter;
				break;
			case VALIDATELISTPARAMETER:
				action = ActionFactory.getValidateListParameter(streamReader);
				runAction = !forParameter;
				break;
			case INPUTROWDATAENTRY:
				action = ActionFactory.getInputRowDataEntry(customizeDao, schemaDao, concurrencyDao, streamReader, ds,
						command);
				runAction = !forParameter;
				break;
			default:
				throw new RuntimeException("Action not implemented");
			}

			if (runAction) {
				action.execute(scope);
			}
		}

		streamReader.nextTag();
	}

	public static boolean populateScopeBySourceName(Scope scope, XMLStreamReader streamReader, DataSource ds,
			SchemaDao schemaDao, ConcurrencyDao concurrencyDao, ReportingDao reportingDao, PortDao portDao,
			DataStoreDao dataStoreDao, String sourceName) throws XMLStreamException, ReportOverLimitException {
		populateScope(scope, portDao, dataStoreDao, reportingDao);
		streamReader.nextTag();

		while (streamReader.getEventType() == 1) {
			String actionName = streamReader.getLocalName();
			streamReader.nextTag();
			IConcertMetricAction action = null;
			if (ExpandedXml.Action.GROUPSCALARFETCH.equals(ExpandedXml.Action.toAction(actionName))) {
				action = ActionFactory.getGroupScalarFetch(schemaDao, concurrencyDao, streamReader, ds);
			} else if (ExpandedXml.Action.STATICSCALARFILL.equals(ExpandedXml.Action.toAction(actionName))) {
				action = ActionFactory.getStaticScalarFill(streamReader);
			} else if (ExpandedXml.Action.COMPUTESCALAR.equals(ExpandedXml.Action.toAction(actionName))) {
				action = ActionFactory.getComputeScalar(streamReader);
			}

			if (action != null && action.execute(scope, sourceName)) {
				return true;
			}

			try {
				streamReader.nextTag();
			} catch (Exception var12) {
				return false;
			}
		}

		return false;
	}

	public Scope getScope() {
		return this.scope;
	}

	public static Message initializeParameters(HashSet<String> requiredMappedParams, XMLStreamReader streamReader,
			Scope scope, Map<String, Object> params)
			throws XMLStreamException, MissingReportParameterException, BadReportParameterException {
		streamReader.nextTag();
		Message errorMessage = null;

		Set<String> missingRequiredParams;
		for (missingRequiredParams = new HashSet(); streamReader.getEventType() == 1
				&& streamReader.getLocalName().equals("Parameter"); streamReader.nextTag()) {
			streamReader.nextTag();
			String name = getNodeValue(streamReader);
			scope.addParameterName(name);
			String literalType = streamReader.getAttributeValue(0);
			String literalValue = getNodeValue(streamReader);
			Literal literal = getLiteralValue(literalType, literalValue);
			Object o = literal.getValue();
			if (o instanceof BigDecimal && literal.getType() == Literal.Type.DECIMAL && ((BigDecimal) o).scale() == 0) {
				BigDecimal big = ((BigDecimal) o).setScale(2);
				literal = new Literal(literal.getType(), big);
			}

			String required = getNodeValue(streamReader);
			String useWebUser = getNodeValue(streamReader);
			boolean isParameterValueScalar = false;
			String paramType = null;
			if (streamReader.getEventType() == 1 && streamReader.getLocalName().equals("ValueType")) {
				paramType = getNodeValue(streamReader);
				isParameterValueScalar = true;
			}

			if (!params.containsKey(name)) {
				if (!isParameterValueScalar) {
					addDefaultParameter(name, literal, Boolean.parseBoolean(required), Boolean.parseBoolean(useWebUser),
							scope);
				} else if (Boolean.parseBoolean(required)) {
					requiredMappedParams.add(name);
				}
			} else {
				boolean isRequiredAndMissing;
				if (!isParameterValueScalar) {
					isRequiredAndMissing = addPostParameter(name, (String) params.get(name), literal,
							Boolean.parseBoolean(required), Boolean.parseBoolean(useWebUser), scope);
				} else {
					isRequiredAndMissing = addPostParameter(name, (String) params.get(name), paramType,
							Boolean.parseBoolean(required), requiredMappedParams, scope);
				}

				if (isRequiredAndMissing) {
					missingRequiredParams.add(name);
				}
			}
		}

		if (!missingRequiredParams.isEmpty()) {
			String missingParamStr = "";
			Iterator<String> it = missingRequiredParams.iterator();

			for (missingParamStr = missingParamStr + it.next(); it
					.hasNext(); missingParamStr = missingParamStr + ", " + it.next()) {
			}

			errorMessage = new Message(false,
					Messages.Key.REPORTING_ERROR_MISSING_REQUIRED_PARAMS_REPLACED_WITH_DEFAULT,
					new Object[] { missingParamStr });
		}

		return errorMessage;
	}

	private static String getNodeValue(XMLStreamReader stream) throws XMLStreamException {
		StringBuilder sb = new StringBuilder();
		stream.next();

		while (stream.getEventType() == 4) {
			sb.append(stream.getText());
			stream.next();
		}

		stream.nextTag();
		return sb.toString();
	}

	private static Literal getLiteralValue(String literalType, String literal) {
		Literal.Type type = Literal.Type.valueOf(literalType.toUpperCase());
		Object value;
		switch (type) {
		case STRING:
			value = literal;
			break;
		case DECIMAL:
			value = new BigDecimal(literal);
			break;
		case DATE:
			value = java.sql.Date.valueOf(literal);
			break;
		case DATETIME:
			java.sql.Date date = java.sql.Date.valueOf(literal);
			value = new Timestamp(date.getTime());
			break;
		default:
			Assert.state(false);
			value = null;
		}

		return new Literal(type, value);
	}

	private static void addDefaultParameter(String name, Literal value, boolean isRequired, boolean useWebUser,
			Scope scope) throws MissingReportParameterException {
		if (isRequired && !useWebUser) {
			if ((value.getType() == Literal.Type.STRING && ((String) value.getValue()).equals(""))
					|| (value.getType() == Literal.Type.DATE
							&& ((Date) value.getValue()).compareTo(Constants.MIN_DATE) < 0)) {
				throw new MissingReportParameterException(name);
			}
		}

		if (useWebUser) {
			scope.add(name, new Literal(value.getType(), UserAccount.getCurrent().getPayeeId()), true);
		} else {
			scope.add(name, value, true);
		}

	}

	private static boolean addPostParameter(String name, String postVal, Literal defValue, boolean isRequired,
			boolean useWebUser, Scope scope) throws BadReportParameterException, MissingReportParameterException {
		boolean isRequiredAndMissing = false;
		if (!postVal.isEmpty() || !isRequired && defValue.getType() != Literal.Type.DECIMAL) {
			try {
				if (defValue.getType() == Literal.Type.DECIMAL) {
					BigDecimal num = Parse.parseDecimal(postVal, false);
					if (num == null) {
						throw new BadReportParameterException(name, "12.34 or -12.34");
					}

					if (!Validation.isValidNumeric(num)) {
						throw new ParameterTooBigException(name);
					}

					scope.add(name, num, true);
				} else if (defValue.getType() == Literal.Type.DATE) {
					Date date = new Date(Long.MIN_VALUE);
					if (postVal != null && postVal.length() != 0) {
						date = Parse.date(postVal);
						if (date == null || !Validation.isValidDate(date)) {
							throw new BadReportParameterException(name, "mm-dd-yyyy");
						}
					}

					scope.add(name, date);
				} else {
					Assert.state(defValue.getType() == Literal.Type.STRING);
					if (StringUtils.isEmpty(postVal) && defValue != null
							&& !StringUtils.isBlank((String) defValue.getValue())) {
						postVal = (String) defValue.getValue();
					}

					scope.add(name, postVal);
				}

				return isRequiredAndMissing;
			} catch (NumberFormatException var9) {
				throw new BadReportParameterException(name, "12.34 or -12.34");
			}
		} else {
			if (isRequired) {
				isRequiredAndMissing = true;
			}

			boolean defValProvided = false;
			if (defValue.getValue() != null) {
				if (defValue.getType() == Literal.Type.STRING) {
					defValProvided = !((String) defValue.getValue()).equals("");
				} else if (defValue.getType() == Literal.Type.DATE) {
					Date date = (Date) defValue.getValue();
					defValProvided = date.compareTo(Constants.MIN_DATE) >= 0 && date.compareTo(Constants.MAX_DATE) <= 0;
				} else {
					defValProvided = true;
				}
			}

			if (!useWebUser && !defValProvided) {
				throw new MissingReportParameterException(name);
			} else {
				addDefaultParameter(name, defValue, isRequired, useWebUser, scope);
				return isRequiredAndMissing;
			}
		}
	}

	private static boolean addPostParameter(String name, String postVal, String valueType, boolean isRequired,
			HashSet<String> requiredMappedParams, Scope scope) throws BadReportParameterException {
		ParameterType paramType = ExpandedXml.ParameterType.toParameterType(valueType);
		boolean isRequiredAndMissing = false;
		if (!postVal.isEmpty() || !isRequired && paramType != ExpandedXml.ParameterType.NUMERIC) {
			try {
				switch (paramType) {
				case NUMERIC:
					BigDecimal num = Parse.parseDecimal(postVal, false);
					if (num == null) {
						throw new BadReportParameterException(name, "12.34 or -12.34");
					}

					if (!Validation.isValidNumeric(num)) {
						throw new ParameterTooBigException(name);
					}

					scope.add(name, num, true);
					break;
				case DATE:
					Date date;
					if (postVal.isEmpty()) {
						date = new Date(Long.MIN_VALUE);
					} else {
						try {
							date = Parse.date(URLDecoder.decode(postVal, "UTF-8"));
						} catch (UnsupportedEncodingException var11) {
							date = null;
						}

						if (!Validation.isValidDate(date)) {
							throw new BadReportParameterException(name, "mm-dd-yyyy");
						}
					}

					scope.add(name, date);
					break;
				default:
					Assert.state(paramType == ExpandedXml.ParameterType.TEXT);
					scope.add(name, postVal);
				}

				return isRequiredAndMissing;
			} catch (NumberFormatException var12) {
				throw new BadReportParameterException(name, "12.34 or -12.34");
			}
		} else {
			requiredMappedParams.add(name);
			if (isRequired) {
				isRequiredAndMissing = true;
			}

			return isRequiredAndMissing;
		}
	}

	@Override
	public void close() throws IOException {
		try {
			this.streamReader.close();
			this.xmlStreamWriter.close();
		} catch (Exception var2) {
		}

	}

	@Override
	public int read(char[] cbuf, int off, int len) throws IOException {
		try {
			while (this.streamReader.hasNext()) {
				if (this.builder.length() >= len) {
					return this.readBuffer(cbuf, off, len);
				}

				if (this.currentExpander != null) {
					this.useCurrentExpander();
				} else {
					String currentTag = this.streamReader.getLocalName();
					if (this.streamReader.getEventType() == 2 && currentTag.equals("XmlBody")) {
						this.xmlStreamWriter.writeEndElement();
						this.xmlStreamWriter.writeEndElement();
						this.xmlStreamWriter.flush();
						this.builder.append(this.writer.toString());
						int remaining = this.builder.length();

						while (this.streamReader.hasNext()) {
							this.streamReader.next();
						}

						return this.readBuffer(cbuf, off, Math.min(remaining, len));
					}

					this.currentExpander = this.getNewExpander(currentTag);
					if (this.currentExpander instanceof DataGridExpander) {
						++this.datagridid;
					}
				}
			}

			int remaining = this.builder.length();
			return remaining == 0 ? -1 : this.readBuffer(cbuf, off, Math.min(remaining, len));
		} catch (DeadlockLoserDataAccessException d) {
			throw d;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	private void useCurrentExpander() throws XMLStreamException, ReportOverLimitException {
		boolean permitted = true;
		if (!(this.currentExpander instanceof HtmlSnippetExpander)) {
			permitted = checkViewPermission(this.scope.getLayoutStack(), this.scope.getViewableMap());
		}

		boolean editable = true;
		if (!(this.currentExpander instanceof HtmlSnippetExpander)) {
			editable = checkEditPermission(this.scope.getLayoutStack(), this.scope.getEditableMap());
		}

		if (permitted) {
			this.currentExpander.read(this.xmlStreamWriter, this.scope, permitted, editable);
			if (this.currentExpander instanceof DataGridExpander) {
				this.columnNameDisplayNameMapping
						.putAll(((DataGridExpander) this.currentExpander).getColumnNameDisplayNameMaping());
			}
		} else {
			this.currentExpander.consumeCurrentNode();
		}

		this.xmlStreamWriter.flush();
		if (this.writer.getLength() == 0) {
			if (permitted && this.currentExpander instanceof DataGridExpander) {
				String curJavascript = ((DataGridExpander) this.currentExpander).getJavascript(this.scope);
				if (curJavascript != null) {
					this.evalDataGridIds.add(((DataGridExpander) this.currentExpander).getDataDridId());
					((DataGridExpander) this.currentExpander).AddComputedRowMappings(this.computedRowResultNameMap);
					if (this.javascript == null) {
						this.javascript = curJavascript;
					} else {
						this.javascript = this.javascript + curJavascript;
					}
				}
			}

			this.currentExpander = null;
		} else {
			this.builder.append(this.writer.toString());
			this.writer.Reset();
		}

	}

	public static BaseExpander getSimpleExpander(String currentTag, XMLStreamReader streamReader, DataSource ds,
			ReportingCommand command, Messages messages, boolean allowException) {
		if (currentTag.equals("NumericScalarDisplay")) {
			return new NumericScalarExpander(streamReader);
		} else if (currentTag.equals("QuickTextDisplay")) {
			return new QuickTextExpander(streamReader);
		} else if (currentTag.equals("TextScalarDisplay")) {
			return new TextScalarExpander(streamReader);
		} else if (currentTag.equals("PickListControl")) {
			return new PickListExpander(streamReader, ds, command);
		} else if (currentTag.equals("TextControl")) {
			return new TextControlExpander(streamReader);
		} else if (currentTag.equals("SubmitButtonDisplay")) {
			return new SubmitButtonExpander(streamReader);
		} else if (currentTag.equals("SignatureControl")) {
			return new SignatureControlExpander(streamReader, ds, messages, command);
		} else if (currentTag.equals("DocumentLinkDisplay")) {
			return new DocumentLinkExpander(streamReader);
		} else if (currentTag.equals("DateScalarDisplay")) {
			return new DateScalarExpander(streamReader);
		} else if (allowException) {
			throw new RuntimeException("UnimplementedNode: " + currentTag);
		} else {
			return null;
		}
	}

	public BaseExpander getNewExpander(String currentTag) {
		BaseExpander expander = getSimpleExpander(currentTag, this.streamReader, this.ds, this.command, this.messages,
				false);
		if (expander != null) {
			return expander;
		} else if (currentTag.equals("WorkflowLinkControl")) {
			return new WorkflowLinkExpander(this.streamReader, this.ds, this.messages);
		} else if (currentTag.equals("FixedGridDisplay")) {
			return new FixedGridExpander(this.streamReader, this.ds, this.command, this.messages);
		} else if (currentTag.equals("DataGridDisplay")) {
			return new DataGridExpander(this.streamReader, this.customizeDao, this.command, this.datagridid,
					this.picklistDao, this.schemaDao, this.isError, this.tableInsertListMap, this.tableEditListMap,
					this.messages);
		} else if (currentTag.equals("ImageDisplay")) {
			return new ImageDisplayExpander(this.streamReader);
		} else if (currentTag.equals("FusionDisplay")) {
			return new FusionDisplayExpander(this.streamReader, this.messages, this.fusion1, this.fusion2, this.fusion3,
					this.fusion4, this.fusion5);
		} else if (currentTag.equals("HtmlSnippet")) {
			return new HtmlSnippetExpander(this.streamReader);
		} else {
			throw new RuntimeException("UnimplementedNode: " + currentTag);
		}
	}

	public static boolean checkViewPermission(Stack<String> layouts, HashMap<String, Boolean> isViewableMap) {
		String[] layoutNames = new String[0];

		for (String layoutName : (String[]) layouts.toArray(layoutNames)) {
			if (isViewableMap.containsKey(layoutName) && !(Boolean) isViewableMap.get(layoutName)) {
				return false;
			}
		}

		return true;
	}

	public static boolean checkEditPermission(Stack<String> layouts, HashMap<String, Boolean> isEditableMap) {
		String[] layoutNames = new String[0];

		for (String layoutName : (String[]) layouts.toArray(layoutNames)) {
			if (isEditableMap.containsKey(layoutName) && !(Boolean) isEditableMap.get(layoutName)) {
				return false;
			}
		}

		return true;
	}

	public String getStyles() {
		return this.styles;
	}

	private int readBuffer(char[] cbuf, int off, int remaining) {
		int i = 0;

		for (int n = remaining; i < n; ++i) {
			cbuf[i + off] = this.builder.charAt(i);
		}

		this.builder.delete(0, remaining);
		return remaining;
	}

	private void copyCurrentNode(XMLStreamWriter writer) {
		try {
			if (this.streamReader.getEventType() == 1) {
				String nodeName = this.streamReader.getLocalName();
				writer.writeStartElement(nodeName);
				int i = 0;

				for (int n = this.streamReader.getAttributeCount(); i < n; ++i) {
					String attribName = this.streamReader.getAttributeLocalName(i);
					String attribValue = this.streamReader.getAttributeValue(i);
					writer.writeAttribute(attribName, attribValue);
				}

				this.streamReader.next();
				if (this.streamReader.isWhiteSpace()) {
					this.streamReader.nextTag();
				}

				while (this.streamReader.getEventType() == 1) {
					this.copyCurrentNode(writer);
					if (this.streamReader.isWhiteSpace()) {
						this.streamReader.nextTag();
					}
				}

				while (this.streamReader.getEventType() == 4) {
					writer.writeCharacters(this.streamReader.getText());
					this.streamReader.next();
				}

				if (this.streamReader.getEventType() == 2) {
					writer.writeEndElement();
				}

				this.streamReader.next();
			}
		} catch (XMLStreamException e) {
			throw new RuntimeException(e);
		}
	}

	public String getJavascript() {
		StringBuilder sb = new StringBuilder();
		sb.append("var canSubmit = true;");
		if (this.javascript != null) {
			sb.append(this.javascript);
		}

		sb.append(JavascriptUtil.getCellHtmlFunction());
		sb.append(JavascriptUtil.getPopulateCurrentRowFunction());
		sb.append(JavascriptUtil.getPopulateVerticalRowFunction());
		sb.append(JavascriptUtil.getGetCellDateValueFunction());
		sb.append(JavascriptUtil.getSetCellStyleFunction());
		sb.append(JavascriptUtil.getParseValueFunction());
		sb.append(JavascriptUtil.getParseDateValueFunction());
		sb.append(JavascriptUtil.getComputedRowValue(this.computedRowResultNameMap));
		sb.append(JavascriptUtil.getEvaluateFunction(this.evalDataGridIds));
		sb.append(JavascriptUtil.getValidateFunction(this.evalDataGridIds));
		sb.append(JavascriptUtil.getValidateRowFunction(this.evalDataGridIds));
		return sb.toString();
	}

	public Message getErrorMessage() {
		return this.errorMessage;
	}

	public HashMap<String, Map<String, String>> getColumnNameDisplayNameMapping() {
		return this.columnNameDisplayNameMapping;
	}

	static {
		SUPPORTED_LOCALES = new Locale[] { Locale.ENGLISH, Locale.GERMAN, new Locale("es", "MX"), new Locale("es"),
				Locale.FRENCH, Locale.ITALIAN, Locale.JAPANESE, Locale.KOREAN, new Locale("nl"), new Locale("pt", "BR"),
				new Locale("sv"), new Locale("tr"), new Locale("zh", "CN"), new Locale("zh", "TW") };
	}

	private static enum Action {
		STATICSCALARFILL, COMPUTEAGGREGATE, COMPUTECOLUMN, COMPUTESCALAR, GROUPSCALARFETCH, QUERYFETCH,
		QUERYSOURCEFETCH, TRANSPOSE, VALIDATELISTPARAMETER, SCALARPARAMETER, INPUTROWDATAENTRY, NOVALUE;

		public static Action toAction(String str) {
			try {
				return valueOf(str.toUpperCase());
			} catch (Exception var2) {
				return NOVALUE;
			}
		}
	}

	private static enum ParameterType {
		DATE, NUMERIC, TEXT;

		public static ParameterType toParameterType(String str) {
			return valueOf(str.toUpperCase());
		}
	}
}
