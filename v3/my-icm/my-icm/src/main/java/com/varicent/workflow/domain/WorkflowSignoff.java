package com.varicent.workflow.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class WorkflowSignoff {
	private final int id;
	private final int nodeId;
	private final String name;
	private final Date start;
	private final Date end;
	private final WorkflowObject object;
	private final List<String> signees;

	public WorkflowSignoff(int id, int nodeId, String name, Date start, Date end, WorkflowObject object) {
		this.id = id;
		this.nodeId = nodeId;
		this.name = name;
		this.start = new Date(start.getTime());
		this.end = end == null ? null : new Date(end.getTime());
		this.object = object;
		this.signees = new ArrayList();
	}

	public void addSignees(Collection<String> signees) {
		this.signees.addAll(signees);
	}

	public Date getEnd() {
		return this.end == null ? null : (Date) this.end.clone();
	}

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public int getNodeId() {
		return this.nodeId;
	}

	public WorkflowObject getObject() {
		return this.object;
	}

	public List<String> getSignees() {
		return Collections.unmodifiableList(this.signees);
	}

	public Date getStart() {
		return (Date) this.start.clone();
	}
}
