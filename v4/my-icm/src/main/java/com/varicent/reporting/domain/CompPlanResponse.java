package com.varicent.reporting.domain;

import java.util.HashMap;
import java.util.Map;

public class CompPlanResponse {
	private Map<String, Object> data = new HashMap();

	public void addData(String key, Object value) {
		this.data.put(key, value);
	}

	public Map<String, Object> getData() {
		return this.data;
	}
}
