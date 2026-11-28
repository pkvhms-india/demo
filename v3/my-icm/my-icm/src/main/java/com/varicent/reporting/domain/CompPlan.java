package com.varicent.reporting.domain;

import org.codehaus.jackson.annotate.JsonIgnore;

public class CompPlan {
	private String id;
	private String name;
	private PulseSetting settings;

	public CompPlan(String id, String name, PulseSetting settings) {
		this.id = id;
		this.name = name;
		this.settings = settings;
	}

	public String getID() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	@JsonIgnore
	public PulseSetting getSettings() {
		return this.settings;
	}
}
