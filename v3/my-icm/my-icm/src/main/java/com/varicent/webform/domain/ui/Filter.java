package com.varicent.webform.domain.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.varicent.common.ui.domain.SelectOption;
import com.varicent.webform.domain.WebFormFilter;

public class Filter {
	private final int id;
	private final String name;
	private final Display display;
	private final List<SelectOption> options;

	public Filter(WebFormFilter definition) {
		this.id = definition.getId();
		this.name = definition.getName();
		this.display = Filter.Display.values()[definition.getDisplay().ordinal()];
		this.options = new ArrayList();
	}

	public void addOption(String value) {
		this.addOption(value, value);
	}

	public void addOption(String name, String value) {
		this.options.add(new SelectOption(name, value));
	}

	public void addOptions(Collection<? extends SelectOption> options) {
		this.options.addAll(options);
	}

	public Display getDisplay() {
		return this.display;
	}

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public List<SelectOption> getOptions() {
		return Collections.unmodifiableList(this.options);
	}

	public static enum Display {
		SELECT, FIELD;
	}
}
