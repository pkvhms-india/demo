package com.varicent.webform.domain;

public interface Expandable {
	boolean isAtRowMax();

	boolean isLastRow();

	void nextRow();
}
