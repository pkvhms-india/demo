package com.varicent.webform.service;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import com.varicent.webform.domain.Expandable;
import com.varicent.webform.domain.WebFormElement;

class ElementQueue {
	private final int columnCount;
	private final List<SortedSet<WebFormElement>> queues;
	private final BitSet done;
	private int[] currentDefinitionRow;
	private boolean dataIncomplete;

	public ElementQueue(int columnCount) {
		this.columnCount = columnCount;
		this.done = new BitSet(columnCount);
		this.queues = new ArrayList();

		for (int i = 0; i < columnCount; ++i) {
			this.queues.add(new TreeSet());
		}

		this.currentDefinitionRow = new int[columnCount];
	}

	public void enqueue(Collection<? extends WebFormElement> elements) {
		for (WebFormElement element : elements) {
			this.enqueue(element);
		}

	}

	public int getDefinitionRow(int column) {
		return this.currentDefinitionRow[column];
	}

	public boolean isDataIncomplete() {
		return this.dataIncomplete;
	}

	public boolean isEmpty() {
		for (SortedSet<WebFormElement> queue : this.queues) {
			if (!queue.isEmpty()) {
				return false;
			}
		}

		return true;
	}

	public void next(int column) {
		WebFormElement element = this.peek(column);
		if (element != null && this.ready(column)) {
			if (element instanceof Expandable) {
				Expandable expandable = (Expandable) element;
				if (expandable.isLastRow()) {
					this.done.set(column);
				} else if (column == element.getLastColumn()) {
					expandable.nextRow();
				}

				if (expandable.isAtRowMax()) {
					this.dataIncomplete = true;
				}
			} else {
				this.done.set(column);
			}

		} else {
			this.done.set(column);
		}
	}

	public void nextRow() {
		for (int i = 0; i < this.columnCount; ++i) {
			if (this.done.get(i) && this.ready(i)) {
				SortedSet<WebFormElement> queue = this.queues.get(i);
				queue.remove(queue.first());
			}
		}

		boolean rowDone = this.done.cardinality() == this.columnCount;
		if (rowDone) {
			for (int i = 0; i < this.columnCount; ++i) {
				int var10002 = this.currentDefinitionRow[i]++;
				this.done.clear(i);
			}
		}

	}

	public WebFormElement peek(int column) {
		SortedSet<WebFormElement> queue = this.queues.get(column);
		return queue.isEmpty() ? null : (WebFormElement) queue.first();
	}

	public boolean ready(int column) {
		WebFormElement element = this.peek(column);
		return element == null ? false : element.getRow() == this.currentDefinitionRow[column];
	}

	private void enqueue(WebFormElement element) {
		int i = element.getColumn();

		for (int n = element.getLastColumn(); i <= n; ++i) {
			this.queues.get(i).add(element);
		}

	}

	public boolean hasOverlappingElements() {
		for (SortedSet<WebFormElement> queue : this.queues) {
			if (queue.size() > 0) {
				List<String> rows = new ArrayList();

				for (WebFormElement element : queue) {
					if (rows.contains(element.getRow() + "")) {
						return true;
					}

					rows.add(element.getRow() + "");
				}
			}
		}

		return false;
	}
}
