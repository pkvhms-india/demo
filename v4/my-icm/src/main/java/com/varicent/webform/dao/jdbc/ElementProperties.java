package com.varicent.webform.dao.jdbc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.varicent.webform.domain.ColumnOptions;
import com.varicent.webform.domain.InputRule;
import com.varicent.webform.domain.WebFormFilter;

public class ElementProperties {
	private final Map<Integer, List<InputRule>> ruleMap = new HashMap();
	private final Map<Integer, List<ColumnOptions>> optionsMap = new HashMap();
	private final Map<Integer, List<WebFormFilter>> filterMap = new HashMap();

	public void addColumnOptions(Collection<ColumnOptions> c) {
		for (ColumnOptions options : c) {
			int elementId = options.getElementId();
			if (this.optionsMap.containsKey(elementId)) {
				this.optionsMap.get(elementId).add(options);
			} else {
				List<ColumnOptions> list = new ArrayList();
				list.add(options);
				this.optionsMap.put(elementId, list);
			}
		}

	}

	public void addElementFilters(Collection<WebFormFilter> c) {
		for (WebFormFilter filter : c) {
			int elementId = filter.getElementId();
			if (this.filterMap.containsKey(elementId)) {
				this.filterMap.get(elementId).add(filter);
			} else {
				List<WebFormFilter> list = new ArrayList();
				list.add(filter);
				this.filterMap.put(elementId, list);
			}
		}

	}

	public void addInputRules(Collection<InputRule> c) {
		for (InputRule rule : c) {
			int elementId = rule.getElementId();
			if (this.ruleMap.containsKey(elementId)) {
				this.ruleMap.get(elementId).add(rule);
			} else {
				List<InputRule> list = new ArrayList();
				list.add(rule);
				this.ruleMap.put(elementId, list);
			}
		}

	}

	public List<ColumnOptions> getColumnOptions(int elementId) {
		return this.optionsMap.containsKey(elementId) ? (List) this.optionsMap.get(elementId) : Collections.emptyList();
	}

	public List<WebFormFilter> getElementFilters(int elementId) {
		return this.filterMap.containsKey(elementId) ? (List) this.filterMap.get(elementId) : Collections.emptyList();
	}

	public List<InputRule> getInputRules(int elementId) {
		return this.ruleMap.containsKey(elementId) ? (List) this.ruleMap.get(elementId) : Collections.emptyList();
	}
}
