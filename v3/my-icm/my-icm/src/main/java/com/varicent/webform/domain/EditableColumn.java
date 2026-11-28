package com.varicent.webform.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.varicent.common.ui.domain.SelectOption;

public class EditableColumn {
	private final int index;
	private final String table;
	private final String column;
	private final List<SelectOption> pickList;
	private final boolean isComment;

	public EditableColumn(int index, String table, String column, boolean isComment,
			Collection<? extends SelectOption> options) {
		this.index = index;
		this.table = table;
		this.column = column;
		this.isComment = isComment;
		if (options == null) {
			this.pickList = null;
		} else {
			this.pickList = new ArrayList(options);
		}

	}

	public String getColumn() {
		return this.column;
	}

	public int getIndex() {
		return this.index;
	}

	public List<SelectOption> getPickList(String content) {
		if (this.pickList == null) {
			return null;
		} else {
			SelectOption current = new SelectOption(content, content);
			List<SelectOption> optionsList = new ArrayList(this.pickList);
			if (!this.optionsListContains(optionsList, content) && !content.isEmpty()) {
				optionsList.add(current);
			}

			return Collections.unmodifiableList(optionsList);
		}
	}

	public boolean optionsListContains(List<SelectOption> optionList, String content) {
		for (SelectOption option : optionList) {
			if (option.getValue().compareTo(content) == 0) {
				return true;
			}
		}

		return false;
	}

	public String getTable() {
		return this.table;
	}

	public boolean isComment() {
		return this.isComment;
	}
}
