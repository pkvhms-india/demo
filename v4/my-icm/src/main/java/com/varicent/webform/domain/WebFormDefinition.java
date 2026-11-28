package com.varicent.webform.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.varicent.webform.domain.ui.CellSpan;

public class WebFormDefinition {
	private final int id;
	private final String name;
	private final Set<WebFormElement> elements;
	private final Set<CellSpan> spans;
	private int lastColumn;
	private String javascriptText;

	public WebFormDefinition(int id, String name) {
		this.id = id;
		this.name = name;
		this.elements = new HashSet();
		this.spans = new HashSet();
		this.javascriptText = "";
	}

	public void addElement(WebFormElement element) {
		this.elements.add(element);
		this.updateLastColumn(element);
	}

	public void setjavaScriptText(String text) {
		this.javascriptText = text;
	}

	public void addElements(Collection<? extends WebFormElement> c) {
		for (WebFormElement element : c) {
			this.addElement(element);
		}

	}

	public void addSpan(CellSpan span) {
		this.spans.add(span);
	}

	public void addSpans(Collection<? extends CellSpan> c) {
		this.spans.addAll(c);
	}

	public int getColumnCount() {
		return this.lastColumn + 1;
	}

	public Set<WebFormElement> getElements() {
		return Collections.unmodifiableSet(this.elements);
	}

	public String getjavascriptText() {
		return this.javascriptText;
	}

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public Set<CellSpan> getSpans() {
		return Collections.unmodifiableSet(this.spans);
	}

	@Override
	public String toString() {
		return this.name;
	}

	private void updateLastColumn(WebFormElement element) {
		this.lastColumn = Math.max(this.lastColumn, element.getLastColumn());
	}
}
