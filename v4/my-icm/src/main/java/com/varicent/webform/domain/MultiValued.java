package com.varicent.webform.domain;

import com.varicent.webform.domain.ui.Cell;

public interface MultiValued {
	Cell getCell(int var1);

	int getColumn();

	int getColumnCount();

	int getLastColumn();

	int getRow();
}
