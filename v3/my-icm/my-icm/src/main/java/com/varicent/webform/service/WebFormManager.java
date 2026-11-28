package com.varicent.webform.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.InvalidWebFormException;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.Filter;
import com.varicent.webform.domain.ui.WebForm;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public interface WebFormManager {
	String LINK_PARAM_PREFIX = "L_";
	String POST_PARAM_PREFIX = "P_";

	boolean canBatchExport(int var1);

	List<WebForm> exportForms(int var1, Map<Integer, String> var2, Map<Integer, Integer> var3)
			throws InvalidWebFormException;

	List<Filter> getFilters(int var1);

	WebForm getForm(int var1, boolean var2, Map<Integer, String> var3, Map<Integer, Integer> var4)
			throws InvalidWebFormException;

	List<WebFormCellStyle> getStyles(int var1);

	List<WebFormDefinition> getViewableForms();

	boolean hasWorkflowFilter(int var1);

	void submit(int var1, Map<Integer, String> var2, List<CellValue> var3, Map<Integer, Integer> var4)
			throws DataSubmitException, GlobalLockException, DatabaseConcurrencyException, CycleException;

	Date getSystemDate();

	int getElementWebFormId(int var1);
}
