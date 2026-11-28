package com.varicent.reporting.domain;

import java.util.Map;

import com.varicent.core.i18n.Message;

public class Rendering {
	private final String styles;
	private final String content;
	private final String javascript;
	private final boolean exportable;
	private final Message error;
	private final Map<String, Object> params;

	public static Rendering empty() {
		return new Rendering("", "", "", true, (Message) null, (Map) null);
	}

	public static Rendering error(Message errorMsg) {
		return new Rendering("", "", "", false, errorMsg, (Map) null);
	}

	public Rendering(String styles, String content, String javascript, boolean exportable, Message errorMsg,
			Map<String, Object> params) {
		this.styles = styles;
		this.content = content;
		this.javascript = javascript;
		this.exportable = exportable;
		this.error = errorMsg;
		this.params = params;
	}

	public boolean canExport() {
		return this.exportable;
	}

	public String getContent() {
		return this.content;
	}

	public String getStyles() {
		return this.styles;
	}

	public String getJavascript() {
		return this.javascript;
	}

	public Message getMessage() {
		return this.error;
	}

	public Map<String, Object> getParams() {
		return this.params;
	}
}
