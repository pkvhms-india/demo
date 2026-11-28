package com.varicent.webform.web;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.codehaus.jackson.map.ObjectMapper;

import com.varicent.core.text.Format;
import com.varicent.security.domain.CSRFCommand;
import com.varicent.security.domain.UserAccount;
import com.varicent.webform.domain.ui.Filter;

public class WebFormCommand extends CSRFCommand {
	private int id;
	private Integer redirectID;
	private String redirectFilterValues;
	private HashMap<Integer, String> overrideFilterValues = new HashMap();
	private int resultRevision;
	private boolean formChanged;
	private String[] filterIds;
	private String[] filterValues;
	private Date systemDate;
	private boolean isXLSXExport = false;
	private boolean isGLEdit;
	private String pageLocale;
	private Map<Integer, String> filterValueMapCache;
	private Map<String, String> ScalarMapCache;

	public void initFilter(List<Filter> filters) {
		Map<Integer, String> filterValueMap = new HashMap(this.getFilterValueMap());
		this.clearFilter();
		this.filterIds = new String[filters.size()];
		this.filterValues = new String[filters.size()];
		int index = 0;

		for (Filter filter : filters) {
			this.filterIds[index] = filter.getId() + "";
			this.filterValues[index] = filterValueMap.get(filter.getId());
			if (this.filterValues[index] == null) {
				this.filterValues[index] = "";
			}

			++index;
		}

		this.clearCache();
	}

	public void clearFilter() {
		this.formChanged = false;
		this.filterIds = new String[0];
		this.filterValues = new String[0];
	}

	public Map<Integer, String> getFilterValueMap() {
		if (this.filterValueMapCache == null) {
			this.filterValueMapCache = new HashMap();
			if (this.filterIds != null) {
				for (int i = 0; i < this.filterIds.length; ++i) {
					Integer filterID = Integer.parseInt(this.filterIds[i]);
					String overrideValue = this.overrideFilterValues.get(filterID);
					if (overrideValue == null) {
						this.filterValueMapCache.put(filterID, this.filterValues[i]);
					} else {
						this.filterValueMapCache.put(filterID, overrideValue);
					}
				}
			}

			this.filterValueMapCache = Collections.unmodifiableMap(this.filterValueMapCache);
		}

		return this.filterValueMapCache;
	}

	public Map<String, String> getScalarMap() {
		if (this.ScalarMapCache == null) {
			Map<Integer, String> filterValueMap = this.getFilterValueMap();
			this.ScalarMapCache = new HashMap(filterValueMap.size() + 2);

			for (Map.Entry<Integer, String> entry : filterValueMap.entrySet()) {
				this.ScalarMapCache.put("_FV" + entry.getKey(), entry.getValue());
			}

			this.ScalarMapCache.put("WebUser_", UserAccount.getCurrent().getPayeeId());
			this.ScalarMapCache.put("Current Date", Format.asISODate(this.systemDate));
			this.ScalarMapCache = Collections.unmodifiableMap(this.ScalarMapCache);
		}

		return this.ScalarMapCache;
	}

	private void clearCache() {
		this.filterValueMapCache = null;
		this.ScalarMapCache = null;
	}

	public boolean getFormChanged() {
		return this.formChanged;
	}

	public int getId() {
		return this.id;
	}

	public int getResultRevision() {
		return this.resultRevision;
	}

	public String[] getFilterIds() {
		return this.filterIds;
	}

	public String[] getFilterValues() {
		return this.filterValues;
	}

	public Date getSystemDate() {
		return this.systemDate;
	}

	public boolean hasFormChanged() {
		return this.formChanged;
	}

	public boolean hasId() {
		return this.id > 0;
	}

	public boolean hasRedirectID() {
		return this.redirectID != null && this.redirectID > 0;
	}

	public void setFormChanged(boolean formChanged) {
		this.formChanged = formChanged;
	}

	public void setId(int id) {
		this.id = id;
	}

	public void setResultRevision(int resultRevision) {
		this.resultRevision = resultRevision;
	}

	public void setFilterIds(String[] filterIds) {
		this.clearCache();
		this.filterIds = filterIds;
	}

	public void setFilterValues(String[] filterValues) {
		this.clearCache();
		this.filterValues = filterValues;
	}

	public void setSystemDate(Date systemDate) {
		this.systemDate = systemDate;
	}

	public void setIsXLSXExport(boolean isXLSXExport) {
		this.isXLSXExport = isXLSXExport;
	}

	public boolean getIsXLSXExport() {
		return this.isXLSXExport;
	}

	public void setIsGLEdit(boolean isGLEdit) {
		this.isGLEdit = isGLEdit;
	}

	public boolean getIsGLEdit() {
		return this.isGLEdit;
	}

	public void setPageLocale(String locale) {
		this.pageLocale = locale;
	}

	public String getPageLocale() {
		return this.pageLocale;
	}

	public Integer getRedirectID() {
		return this.redirectID;
	}

	public void setRedirectID(Integer redirectID) {
		this.redirectID = redirectID;
	}

	public void toggleRedirectIfAppropriate(List<Filter> filters) {
		if (this.hasRedirectID() && this.hasId()) {
			this.id = this.redirectID;
		}

		if (this.getRedirectFilterValues().trim().length() > 0) {
			Map<String, Integer> filterNameMap = new HashMap();
			if (filters != null) {
				for (Filter filter : filters) {
					filterNameMap.put(filter.getName(), filter.getId());
				}
			}

			ObjectMapper mapper = new ObjectMapper();

			try {
				Map<String, String> rootAsMap = (Map) mapper.readValue(this.getRedirectFilterValues(), Map.class);

				for (Map.Entry<String, String> entry : rootAsMap.entrySet()) {
					Integer id = filterNameMap.get(entry.getKey());
					if (id != null) {
						this.overrideFilterValues.put(id, entry.getValue());
					}
				}

				this.clearCache();
			} catch (Exception var8) {
			}
		}

	}

	public String getRedirectFilterValues() {
		return this.redirectFilterValues;
	}

	public void setRedirectFilterValues(String redirectFilterValues) {
		this.redirectFilterValues = redirectFilterValues;
	}
}
