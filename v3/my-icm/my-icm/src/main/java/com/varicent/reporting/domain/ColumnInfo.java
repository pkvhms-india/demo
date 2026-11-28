package com.varicent.reporting.domain;

import java.math.BigDecimal;
import java.util.List;

import com.varicent.common.time.domain.Frequency;
import com.varicent.common.ui.domain.CellStyle;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.text.NumericFormat;
import com.varicent.customize.domain.CustomType;

public class ColumnInfo {
	private final String columnName;
	private final String displayName;
	private final BigDecimal width;
	private final String headerStyleName;
	private final ColumnLink link;
	private final NumericFormat numericFormat;
	private final PRDateFormat dateFormat;
	private final ConditionalFormats conditionalFormats;
	private final Frequency referencedFrequency;
	private final Type type;
	private final Boolean initiallyShow;
	private final Object defaultValue;
	private final Boolean isEditable;
	private final PicklistDisplayOptions options;
	private final int order;
	private final Boolean useRowTextAlignment;
	private final CellStyle.Alignment headerTextAlignment;
	private final Boolean wrapText;
	private final int maxWidth;
	private final CellStyle.VerticalAlignment verticalAlignment;

	public static Type getType(CustomType ct) {
		if (ct == CustomType.NUMERIC) {
			return ColumnInfo.Type.NUMERIC;
		} else if (ct == CustomType.TEXT) {
			return ColumnInfo.Type.VARCHAR;
		} else if (ct == CustomType.COMMENT) {
			return ColumnInfo.Type.COMMENT;
		} else {
			return ct == CustomType.DATE ? ColumnInfo.Type.DATE : ColumnInfo.Type.VARCHAR;
		}
	}

	public ColumnInfo(String key, String displayName, BigDecimal width, String headerStyleName, ColumnLink link,
			NumericFormat numericFormat, PRDateFormat dateFormat, ConditionalFormats conditionalFormats,
			Frequency referencedFrequency, Type type, Boolean initiallyShow, Object defaultVal, Boolean isEditable,
			PicklistDisplayOptions options, int order, Boolean useRowTextAlignemnt,
			CellStyle.Alignment headerTextAlignemnt, Boolean wrapText, int maxWidth,
			CellStyle.VerticalAlignment verticalAlignment) {
		this.columnName = key;
		this.displayName = displayName;
		this.width = width;
		this.headerStyleName = headerStyleName;
		this.link = link;
		this.numericFormat = numericFormat;
		this.dateFormat = dateFormat;
		this.conditionalFormats = conditionalFormats;
		this.referencedFrequency = referencedFrequency;
		this.type = type;
		this.initiallyShow = initiallyShow;
		this.defaultValue = defaultVal;
		this.isEditable = isEditable;
		this.options = options;
		this.order = order;
		this.useRowTextAlignment = useRowTextAlignemnt;
		this.headerTextAlignment = headerTextAlignemnt;
		this.wrapText = wrapText;
		this.maxWidth = maxWidth;
		this.verticalAlignment = verticalAlignment;
	}

	public String getColumnName() {
		return this.columnName;
	}

	public int getOrder() {
		return this.order;
	}

	public String getDisplayName() {
		return this.displayName;
	}

	public BigDecimal getWidth() {
		return this.width;
	}

	public String getHeaderStyleName() {
		return this.headerStyleName;
	}

	public NumericFormat getNumericFormat() {
		return this.numericFormat;
	}

	public PRDateFormat getDateFormat() {
		return this.dateFormat;
	}

	public ColumnLink getLink() {
		return this.link;
	}

	public Frequency getFrequency() {
		return this.referencedFrequency;
	}

	public PicklistDisplayOptions getPicklistOptions() {
		return this.options;
	}

	public String getConditionalStyle(DataTable data, int index, Scope scope) throws ReportOverLimitException {
		return this.conditionalFormats.getConditionalStyle(data, index, scope);
	}

	public NumericFormat determineNumericFormat(DataTable data, int index, Scope scope)
			throws ReportOverLimitException {
		NumericFormat condNumericFormat = this.conditionalFormats.getNumericFormat(data, index, scope);
		return condNumericFormat == null ? this.numericFormat : condNumericFormat;
	}

	public String getType() {
		return this.type.toString();
	}

	public Boolean getInitiallyShow() {
		return this.initiallyShow;
	}

	public Object getDefaultValue() {
		return this.defaultValue;
	}

	public Boolean isEditable() {
		return this.isEditable;
	}

	public Boolean isUseRowTextAlignment() {
		return this.useRowTextAlignment;
	}

	public CellStyle.Alignment getHeaderTextAlignment() {
		return this.headerTextAlignment;
	}

	public Boolean WrapText() {
		return this.wrapText;
	}

	public int MaxWidth() {
		return this.maxWidth;
	}

	public CellStyle.VerticalAlignment getVerticalAlignment() {
		return this.verticalAlignment;
	}

	public static ColumnInfo getInfoFromList(List<ColumnInfo> columnList, String name) {
		for (ColumnInfo info : columnList) {
			if (info.getColumnName().equals(name)) {
				return info;
			}
		}

		return null;
	}

	public static enum Type {
		VARCHAR, NUMERIC, DATE, COMMENT;
	}
}
