package com.varicent.webform.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.time.dao.TimeDao;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.InvalidWebFormException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.webform.dao.WebFormDao;
import com.varicent.webform.domain.MultiValued;
import com.varicent.webform.domain.SingleValued;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.WebFormElement;
import com.varicent.webform.domain.WebFormFilter;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.CellSpan;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.Filter;
import com.varicent.webform.domain.ui.WebForm;
import com.varicent.webform.domain.ui.WebFormCellStyle;
import com.varicent.workflow.dao.WorkflowDao;

@Service("webFormManager")
@Transactional(readOnly = true)
public class WebFormManagerImpl implements WebFormManager {
	private final WebFormDao webFormDao;
	private final TimeDao timeDao;
	private final WorkflowDao workflowDao;

	@Autowired
	public WebFormManagerImpl(WebFormDao webFormDao, TimeDao timeDao, WorkflowDao workflowDao) {
		this.webFormDao = webFormDao;
		this.timeDao = timeDao;
		this.workflowDao = workflowDao;
	}

	@Override
	public boolean canBatchExport(int formId) {
		return this.webFormDao.hasExportFilter(formId);
	}

	@Override
	public List<WebForm> exportForms(int formId, Map<Integer, String> filterValues,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap) throws InvalidWebFormException {
		if (!this.authorized(formId)) {
			return Collections.emptyList();
		} else {
			WebFormFilter exportFilter = this.webFormDao.getExportFilter(formId);
			if (exportFilter == null) {
				return Collections.emptyList();
			} else {
				List<WebFormFilter> filters = this.webFormDao.getFilters(formId);
				List<SelectOption> filterOptions = this.webFormDao.getFilterOptions(exportFilter);
				List<WebForm> forms = new ArrayList();
				int exportFilterId = exportFilter.getId();

				for (SelectOption filterOption : filterOptions) {
					Map<Integer, String> exportFilterValues = new HashMap();
					int i = 0;

					for (int n = filters.size(); i < n; ++i) {
						WebFormFilter filter = filters.get(i);
						int filterId = filter.getId();
						exportFilterValues.put(filterId, filterId == exportFilterId ? filterOption.getValue()
								: (String) filterValues.get(filterId));
					}

					forms.add(this.getForm(formId, true, exportFilterValues, visibleTabIdWorkflowObjectIdMap));
				}

				return forms;
			}
		}
	}

	@Override
	public List<Filter> getFilters(int formId) {
		if (!this.authorized(formId)) {
			return Collections.emptyList();
		} else {
			List<WebFormFilter> filterDefs = this.webFormDao.getFilters(formId);
			List<Filter> filters = new ArrayList();

			for (WebFormFilter filterDef : filterDefs) {
				Filter filter = new Filter(filterDef);
				if (filter.getDisplay() == Filter.Display.SELECT) {
					List<SelectOption> filterOptions = this.webFormDao.getFilterOptions(filterDef);
					List<SelectOption> modifiedFilterOptions = new ArrayList();

					for (SelectOption filterOption : filterOptions) {
						String filterValue = filterOption.getValue();
						if (!filterValue.equals("")) {
							modifiedFilterOptions.add(filterOption);
						}
					}

					filter.addOptions(modifiedFilterOptions);
				}

				filters.add(filter);
			}

			return filters;
		}
	}

	@Override
	public WebForm getForm(int formId, boolean isExport, Map<Integer, String> filterValues,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap) throws InvalidWebFormException {
		if (formId <= 0) {
			return new WebForm(false);
		} else if (!this.authorized(formId)) {
			throw new InvalidWebFormException(new Message(Messages.Key.WEBFORMS_ERROR_UNAVAILABLE, new Object[0]));
		} else if (!this.isFilterMapEmpty(filterValues)
				|| !this.webFormDao.isFilterFirst(formId) && !this.webFormDao.hasWorkflowFilter(formId)) {
			LinkTabVerifier linkTabVerifier = new LinkTabVerifier(visibleTabIdWorkflowObjectIdMap,
					this.workflowDao.getWebReportIdWorkflowIdMap(), this.workflowDao.getWebFormIdWorkflowIdMap());
			WebFormDefinition definition = this.webFormDao.loadFormDefinition(formId, filterValues, linkTabVerifier);
			int columnCount = definition.getColumnCount();
			ElementQueue elementQueue = new ElementQueue(columnCount);
			elementQueue.enqueue(definition.getElements());
			if (elementQueue.hasOverlappingElements()) {
				throw new InvalidWebFormException(new Message(Messages.Key.WEBFORMS_ERROR_INVALID, new Object[0]));
			} else {
				String formTitle = null;
				WebFormFilter exportFilter = this.webFormDao.getExportFilter(formId);
				if (exportFilter != null) {
					List<SelectOption> filterOptions = this.webFormDao.getFilterOptions(exportFilter);
					Iterator<Integer> keyIter = filterValues.keySet().iterator();

					for (int i = 0; i < filterValues.keySet().size(); ++i) {
						int key = keyIter.next();
						if (key == exportFilter.getId()) {
							for (SelectOption filterOption : filterOptions) {
								if (filterValues.get(key) != null
										&& filterValues.get(key).equals(filterOption.getValue())) {
									formTitle = "(" + filterOption.getValue() + ") " + filterOption.getName();
									break;
								}
							}
						}
					}
				} else if (filterValues != null && filterValues.size() == 1) {
					int selectedFilterId = filterValues.keySet().iterator().next();

					for (Filter filter : this.getFilters(formId)) {
						if (filter.getId() == selectedFilterId) {
							for (SelectOption option : filter.getOptions()) {
								if (option.getValue().compareTo(filterValues.get(selectedFilterId)) == 0) {
									formTitle = "(" + option.getValue() + ") " + option.getName();
									break;
								}
							}
						}
					}
				}

				SpanMap spanMap = new SpanMap(definition.getSpans());
				List<Cell[]> rows = new ArrayList();
				List<CellSpan[]> spans = new ArrayList();

				while (!elementQueue.isEmpty()) {
					Cell[] row = new Cell[columnCount];
					CellSpan[] span = new CellSpan[columnCount];

					for (int j = 0; j < columnCount; ++j) {
						WebFormElement element = elementQueue.peek(j);
						span[j] = spanMap.get(elementQueue.getDefinitionRow(j), j);
						if (element != null && elementQueue.ready(j)) {
							if (element instanceof SingleValued) {
								SingleValued single = (SingleValued) element;
								row[j] = single.getCell();
							} else if (element instanceof MultiValued) {
								MultiValued multi = (MultiValued) element;
								boolean wait = false;
								int column = multi.getColumn();

								for (int n = multi.getLastColumn(); column <= n; ++column) {
									if (element != elementQueue.peek(column)) {
										wait = true;
										break;
									}
								}

								if (wait) {
									row[j] = Cell.emptyCell();
									continue;
								}

								row[j] = multi.getCell(j);
							} else {
								Assert.state(false);
							}
						} else {
							row[j] = Cell.emptyCell();
						}

						elementQueue.next(j);
					}

					elementQueue.nextRow();
					rows.add(row);
					spans.add(span);
				}

				int rowCount = rows.size();
				Cell[][] formGrid = new Cell[rowCount][columnCount];
				rows.toArray(formGrid);
				CellSpan[][] spanGrid = new CellSpan[rowCount][columnCount];
				spans.toArray(spanGrid);
				List<WebFormCellStyle> styles = this.webFormDao.getStyles(formId);
				return new WebForm(formGrid, spanGrid, elementQueue.isDataIncomplete(), definition.getjavascriptText(),
						formTitle, styles);
			}
		} else {
			return new WebForm(true);
		}
	}

	@Override
	public List<WebFormCellStyle> getStyles(int formId) {
		return this.authorized(formId) ? this.webFormDao.getStyles(formId) : new ArrayList();
	}

	@Override
	public List<WebFormDefinition> getViewableForms() {
		return this.webFormDao.getViewableForms();
	}

	@Override
	public boolean hasWorkflowFilter(int formId) {
		return this.webFormDao.hasWorkflowFilter(formId);
	}

	@Override
	@Transactional(readOnly = false)
	public void submit(int formId, Map<Integer, String> filterValues, List<CellValue> cellValues,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap)
			throws DataSubmitException, GlobalLockException, DatabaseConcurrencyException, CycleException {
		if (this.authorized(formId)) {
			LinkTabVerifier linkTabVerifier = new LinkTabVerifier(visibleTabIdWorkflowObjectIdMap,
					this.workflowDao.getWebReportIdWorkflowIdMap(), this.workflowDao.getWebFormIdWorkflowIdMap());
			this.webFormDao.submit(formId, filterValues, cellValues, linkTabVerifier);
		}

	}

	private boolean authorized(int formId) {
		for (WebFormDefinition form : this.webFormDao.getViewableForms()) {
			if (form.getId() == formId) {
				return true;
			}
		}

		return false;
	}

	@Override
	public Date getSystemDate() {
		return this.timeDao.getSystemDate();
	}

	@Override
	public int getElementWebFormId(int elementId) {
		return this.webFormDao.getElementWebFormId(elementId);
	}

	private boolean isFilterMapEmpty(Map<Integer, String> filterValues) {
		for (String value : filterValues.values()) {
			if (value.length() > 0) {
				return false;
			}
		}

		return true;
	}
}
