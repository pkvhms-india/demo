package com.varicent.webform.dao.jdbc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.webform.domain.WebFormAdmin;
import com.varicent.webform.domain.WebFormElement;
import com.varicent.webform.domain.WebFormSink;
import com.varicent.webform.domain.WebFormSource;
import com.varicent.webform.domain.ui.CellValue;

class UserInput {
	private final Map<Integer, WebFormAdmin> admins;
	private final Map<Integer, WebFormSource> sources;
	private final Map<Integer, WebFormSink> sinks;
	private final Map<Integer, Map<Integer, Row>> adminValues;
	private final Map<Integer, Map<Integer, Row>> sourceValues;
	private final Map<Integer, Map<Integer, Row>> sinkValues;

	public UserInput(Collection<WebFormAdmin> admins, Collection<WebFormSource> sources, Collection<WebFormSink> sinks)
			throws DataSubmitException {
		this.admins = this.toElementMap(admins);
		this.sources = this.toElementMap(sources);
		this.sinks = this.toElementMap(sinks);
		this.adminValues = new HashMap();
		this.sourceValues = new HashMap();
		this.sinkValues = new HashMap();
	}

	public Collection<Row> getAdminRows(int elementId) {
		return this.adminValues.containsKey(elementId) ? this.adminValues.get(elementId).values() : new ArrayList();
	}

	public Collection<WebFormAdmin> getAdmins() {
		return this.admins.values();
	}

	public Collection<Row> getSinkRows(int elementId) {
		return this.sinkValues.containsKey(elementId) ? this.sinkValues.get(elementId).values() : new ArrayList();
	}

	public Collection<WebFormSink> getSinks() {
		return this.sinks.values();
	}

	public Collection<Row> getSourceRows(int elementId) {
		return this.sourceValues.containsKey(elementId) ? this.sourceValues.get(elementId).values() : new ArrayList();
	}

	public Collection<WebFormSource> getSources() {
		return this.sources.values();
	}

	private void addEntry(Map<Integer, Map<Integer, Row>> valueMap, CellValue cellValue) {
		int elementId = cellValue.getElementId();
		if (!valueMap.containsKey(elementId)) {
			valueMap.put(elementId, new HashMap());
		}

		Map<Integer, Row> rowMap = valueMap.get(elementId);
		int row = cellValue.getRow();
		if (!rowMap.containsKey(row)) {
			rowMap.put(row, new Row(row));
		}

		rowMap.get(row).add(cellValue);
	}

	public void distribute(Collection<CellValue> cellValues, boolean isGlobalLocked, boolean isFormProtected)
			throws DataSubmitException {
		for (CellValue cellValue : cellValues) {
			int elementId = cellValue.getElementId();
			boolean canEdit = !isGlobalLocked || !isFormProtected;
			if (this.admins.containsKey(elementId)) {
				if (!isGlobalLocked) {
					this.addEntry(this.adminValues, cellValue);
				}
			} else if (this.sources.containsKey(elementId)) {
				if (canEdit) {
					this.addEntry(this.sourceValues, cellValue);
				}
			} else {
				if (!this.sinks.containsKey(elementId)) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
				}

				if (canEdit) {
					this.addEntry(this.sinkValues, cellValue);
				}
			}
		}

	}

	private <T extends WebFormElement> Map<Integer, T> toElementMap(Collection<T> elements) {
		Map<Integer, T> map = new HashMap();

		for (T element : elements) {
			map.put(element.getId(), element);
		}

		return map;
	}

	static class Row {
		private final int index;
		private final List<CellValue> values;

		public Row(int index) {
			this.index = index;
			this.values = new ArrayList();
		}

		public void add(CellValue value) {
			this.values.add(value);
		}

		public int getIndex() {
			return this.index;
		}

		public List<CellValue> getValues() {
			return Collections.unmodifiableList(this.values);
		}
	}
}
