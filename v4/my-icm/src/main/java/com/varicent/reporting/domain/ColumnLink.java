package com.varicent.reporting.domain;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamWriter;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.text.Format;
import com.varicent.core.util.LinkUrlExpander;

public class ColumnLink {
	private boolean isFactorableLink;
	private String document;
	private String target;
	private boolean openInNewWindow;
	private List<LinkParam> params;
	private boolean isTargetReport;
	private Integer targetObjectId;
	private String webTabID;

	public String getLinkTarget() {
		return this.openInNewWindow ? "_blank" : "_self";
	}

	public ColumnLink(XMLStreamReader streamReader) throws XMLStreamException {
		this.document = streamReader.getAttributeValue((String) null, "Document");
		this.openInNewWindow = Boolean.parseBoolean(streamReader.getAttributeValue((String) null, "OpenInNewWindow"));
		streamReader.nextTag();
		this.webTabID = null;
		if (streamReader.getLocalName().equals("WebTabID")) {
			this.webTabID = XMLStreamUtility.getCurrentNodeValue(streamReader);
		}

		streamReader.nextTag();
		this.params = new ArrayList();
		this.isFactorableLink = false;
		this.isTargetReport = false;

		String name;
		String type;
		String value;
		for (this.targetObjectId = null; streamReader.getEventType() == 1; this.params
				.add(new LinkParam(name, type, value))) {
			name = streamReader.getAttributeValue((String) null, "Name");
			type = streamReader.getAttributeValue((String) null, "Type");
			value = XMLStreamUtility.getCurrentNodeValue(streamReader);
			if (name.equals("ReportID")) {
				this.isTargetReport = true;
			}

			if (name.equals("ReportID") || name.equals("FormID")) {
				this.isFactorableLink = true;
				this.targetObjectId = Integer.parseInt(value);
			}
		}

		streamReader.nextTag();
		streamReader.nextTag();
	}

	public String generateLinkUrl(int rowIndex, DataTable data, Scope scope) throws ReportOverLimitException {
		try {
			return this.getLinkAttribute(rowIndex, data, scope, true);
		} catch (UnsupportedEncodingException var5) {
			return null;
		}
	}

	private String getScalarValueFromParam(Scope scope, LinkParam param) throws ReportOverLimitException {
		String scalarName = param.getValue();
		String value;
		if (scope.getType(scalarName) == Scope.Type.DATE) {
			value = Format.asShortDate(scope.getDateTime(scalarName));
		} else if (scope.getType(scalarName) == Scope.Type.DECIMAL) {
			value = Format.asTrimmedNumber(scope.getDecimal(scalarName));
		} else {
			value = scope.getObject(scalarName).toString();
		}

		return value;
	}

	public int generateLink(XMLStreamWriter writer, int rowIndex, DataTable data, Scope scope)
			throws XMLStreamException, ReportOverLimitException {
		int length = 0;
		this.target = this.openInNewWindow ? "_blank" : "_self";
		writer.writeStartElement("Link");
		length += 6;
		if (this.isFactorableLink) {
			writer.writeAttribute("Document", this.document);
			length += this.document.length() + 9;
			writer.writeAttribute("Target", this.target);
			writer.writeStartElement("Params");
			length += 8;

			for (LinkParam param : this.params) {
				writer.writeStartElement("Param");
				length += 7;
				writer.writeAttribute("Name", "L_" + param.getName());
				writer.writeAttribute("Type", param.getType());
				String value = "";
				if (param.getType().equals("RowValue")) {
					value = Format.asValueString(data.getObject(rowIndex, param.getValue()));
				} else if (param.getType().equals("Scalar")) {
					if (scope.isNull(param.getValue())) {
						value = "";
					} else if (scope.getType(param.getValue()) != Scope.Type.DATE
							|| !scope.isNullDate(param.getValue())) {
						value = this.getScalarValueFromParam(scope, param);
					}
				} else {
					value = param.getValue();
				}

				try {
					value = URLEncoder.encode(value, "UTF-8");
				} catch (Exception var10) {
				}

				writer.writeCharacters(value);
				length += value.length();
				writer.writeEndElement();
				length += 9;
			}

			writer.writeEndElement();
			length += 9;
			if (this.webTabID != null && this.targetObjectId != null) {
				boolean webTabApplies = false;
				if (this.isTargetReport) {
					webTabApplies = scope.isWebReportInTheTab(this.targetObjectId, Integer.parseInt(this.webTabID));
				} else {
					webTabApplies = scope.isWebFormInTheTab(this.targetObjectId, Integer.parseInt(this.webTabID));
				}

				if (webTabApplies) {
					writer.writeStartElement("WebTabID");
					length += 10;
					writer.writeCharacters(this.webTabID);
					++length;
					writer.writeEndElement();
					length += 11;
				}
			}
		} else {
			String url = new String(this.document);
			url = this.replaceUrlLinkParameters(rowIndex, data, scope, url);
			writer.writeAttribute("Document", url);
			writer.writeAttribute("Target", this.target);
		}

		writer.writeEndElement();
		length += 7;
		return length;
	}

	private String replaceUrlLinkParameters(int rowIndex, DataTable data, Scope scope, String url)
			throws ReportOverLimitException {
		LinkUrlExpander urlExpander = new ColumnLinkUrlExpander(scope, data, rowIndex);
		return urlExpander.getExpandedUrl(url);
	}

	public String getLinkAttribute(int rowIndex, DataTable data, Scope scope, boolean paginatedDataGrid)
			throws UnsupportedEncodingException, ReportOverLimitException {
		String url = this.document;
		String paramList = "";
		if (this.isFactorableLink) {
			for (LinkParam element : this.params) {
				LinkParam tempParam = element;
				String name = "L_" + tempParam.getName();
				String value = "";
				if (tempParam.getType().equals("RowValue")) {
					value = data.getValue(rowIndex, tempParam.getValue());
				} else if (tempParam.getType().equals("Scalar")) {
					if (scope.isNull(tempParam.getValue())) {
						value = "";
					} else if (scope.getType(tempParam.getValue()) != Scope.Type.DATE
							|| !scope.isNullDate(tempParam.getValue())) {
						value = this.getScalarValueFromParam(scope, tempParam);
					}
				} else {
					value = tempParam.getValue();
				}

				if (paramList.equals("")) {
					paramList = paramList + name + "=" + this.encodeParameterValue(value);
				} else {
					paramList = paramList + "&" + name + "=" + this.encodeParameterValue(value);
				}
			}

			paramList = paramList + this.getWebTabIdParam(scope);
			if (!paramList.equals("")) {
				url = url + "?" + paramList;
			}
		} else {
			LinkUrlExpander urlExpander = new ColumnLinkUrlExpander(scope, data, rowIndex);
			url = urlExpander.getExpandedUrl(url);
		}

		if (this.openInNewWindow && !paginatedDataGrid) {
			url = "N-" + url;
		}

		if (!paginatedDataGrid) {
			url = URLEncoder.encode(url, "UTF-8");
		}

		return url;
	}

	private String encodeParameterValue(String value) throws UnsupportedEncodingException {
		value = URLEncoder.encode(value, "UTF-8");
		value = URLEncoder.encode(value, "UTF-8");
		return value;
	}

	public String getLinkAttribute(Scope scope) throws UnsupportedEncodingException, ReportOverLimitException {
		String url = this.document;
		String paramList = "";
		if (this.isFactorableLink) {
			for (LinkParam element : this.params) {
				LinkParam tempParam = element;
				String name = "L_" + tempParam.getName();
				String value = "";
				if (tempParam.getType().equals("Scalar")) {
					if (scope.isNull(tempParam.getValue())) {
						value = "";
					} else {
						value = this.getScalarValueFromParam(scope, tempParam);
					}
				} else {
					value = tempParam.getValue();
				}

				if (paramList.equals("")) {
					paramList = paramList + name + "=" + this.encodeParameterValue(value);
				} else {
					paramList = paramList + "&" + name + "=" + this.encodeParameterValue(value);
				}
			}

			paramList = paramList + this.getWebTabIdParam(scope);
			if (!paramList.equals("")) {
				url = url + "?" + paramList;
			}
		} else {
			LinkUrlExpander expander = new ColumnLinkUrlExpander(scope, (DataTable) null, 0) {
				@Override
				protected boolean isParamExpandable(LinkParam param) {
					return param.getType().equals("Scalar");
				}
			};
			url = expander.getExpandedUrl(url);
		}

		if (this.openInNewWindow) {
			url = "N-" + url;
		}

		return URLEncoder.encode(url, "UTF-8");
	}

	private String getWebTabIdParam(Scope scope) throws UnsupportedEncodingException {
		if (this.webTabID != null && this.targetObjectId != null) {
			boolean webTabApplies = false;
			if (this.isTargetReport) {
				webTabApplies = scope.isWebReportInTheTab(this.targetObjectId, Integer.parseInt(this.webTabID));
			} else {
				webTabApplies = scope.isWebFormInTheTab(this.targetObjectId, Integer.parseInt(this.webTabID));
			}

			if (webTabApplies) {
				return "&tabId=" + this.encodeParameterValue(this.webTabID);
			}
		}

		return "";
	}

	private class ColumnLinkUrlExpander extends LinkUrlExpander {
		private Scope scope;
		private DataTable data;
		private int rowIndex;

		public ColumnLinkUrlExpander(Scope scope, DataTable data, int rowIndex) {
			super(ColumnLink.this.params);
			this.scope = scope;
			this.data = data;
			this.rowIndex = rowIndex;
		}

		@Override
		protected boolean isParamExpandable(LinkParam param) {
			return param.getType().equals("RowValue") || param.getType().equals("Scalar");
		}

		@Override
		protected String getParamExpandedValue(LinkParam param) throws ReportOverLimitException {
			String value = "";
			if (param.getType().equals("RowValue")) {
				value = this.data.getValue(this.rowIndex, param.getValue());

				try {
					value = URLEncoder.encode(value, "UTF-8");
				} catch (UnsupportedEncodingException var5) {
				}
			} else if (param.getType().equals("Scalar")) {
				if (!this.scope.isNull(param.getValue())) {
					value = ColumnLink.this.getScalarValueFromParam(this.scope, param);
				}

				try {
					value = URLEncoder.encode(value, "UTF-8");
				} catch (UnsupportedEncodingException var4) {
				}
			}

			return value;
		}

		@Override
		protected String getParamVariable(LinkParam param) {
			return param.getType().equals("RowValue") ? MessageFormat.format("Source.{0}", param.getValue())
					: param.getValue();
		}
	}
}
