package com.varicent.webform.dao;

import java.util.List;
import java.util.Map;

import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.WebFormFilter;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public interface WebFormDao {
	WebFormFilter getExportFilter(int var1);

	List<SelectOption> getFilterOptions(WebFormFilter var1);

	List<WebFormFilter> getFilters(int var1);

	String getFormName(int var1);

	List<WebFormCellStyle> getStyles(int var1);

	List<WebFormDefinition> getViewableForms();

	WebFormFilter getWorkflowFilter(int var1);

	boolean hasExportFilter(int var1);

	boolean hasSimpleFilter(int var1);

	boolean hasWorkflowFilter(int var1);

	boolean isFilterFirst(int var1);

	WebFormDefinition loadFormDefinition(int var1, Map<Integer, String> var2, LinkTabVerifier var3);

	void submit(int var1, Map<Integer, String> var2, List<CellValue> var3, LinkTabVerifier var4)
			throws DataSubmitException, GlobalLockException, DatabaseConcurrencyException, CycleException;

	int getElementWebFormId(int var1);
}
