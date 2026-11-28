package com.varicent.webform.domain;

import com.varicent.webform.domain.ui.Cell;

public interface SingleValued {
	Cell getCell();

	int getColumn();

	int getRow();
}
