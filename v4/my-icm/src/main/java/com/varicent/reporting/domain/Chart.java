package com.varicent.reporting.domain;

public class Chart {
	private final String styles;
	private final String content;

	public static Chart empty() {
		return new Chart("", "");
	}

	public Chart(String styles, String content) {
		this.styles = styles;
		this.content = content;
	}

	public String getContent() {
		return this.content;
	}

	public String getStyles() {
		return this.styles;
	}
}
