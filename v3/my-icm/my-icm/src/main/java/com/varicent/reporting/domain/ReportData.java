package com.varicent.reporting.domain;

import java.util.HashMap;
import java.util.Map;

import com.varicent.core.i18n.Message;

public class ReportData {
	public Message errorMessage = null;
	public final Map<String, Object> data = new HashMap();
}
