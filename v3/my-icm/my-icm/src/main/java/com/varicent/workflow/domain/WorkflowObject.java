package com.varicent.workflow.domain;

import org.springframework.util.Assert;

import com.varicent.core.text.Format;

public class WorkflowObject {
	private final int objectId;
	private final Type type;
	private final String id;
	private final String name;

	public WorkflowObject(int objectId, Type type, String id, String name) {
		this.objectId = objectId;
		this.type = type;
		this.id = id;
		this.name = name;
	}

	public WorkflowObject(WorkflowObject object) {
		this.objectId = object.objectId;
		this.type = object.type;
		this.id = object.id;
		this.name = object.name;
	}

	public String getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public int getObjectId() {
		return this.objectId;
	}

	public Type getType() {
		return this.type;
	}

	public String getUrl() {
		return this.type.toUrl(this.id);
	}

	@Override
	public String toString() {
		switch (this.type) {
		case COMP_PLAN:
		case TAILORED_REPORT:
			return Format.asObjectString(this.id, this.name);
		case DOCUMENT:
		case WEB_FORM:
		case WEB_REPORT:
		case TAB:
		case DRAW_ASSIGNMENT:
		case DRAW_REPORT:
			return this.name;
		default:
			Assert.state(false);
			return null;
		}
	}

	public static enum Type {
		DATA, COMP_PLAN("/ledger/detail.html", "plan"), TAILORED_REPORT("/ledger/detail.html", "plan"),
		DOCUMENT("/documents/download.do", "id"), WEB_FORM("/webforms/index.html", "signoffId"),
		WEB_REPORT("/reporting/index.html", "L_ReportID"), TAB, DRAW_ASSIGNMENT, DRAW_REPORT, PULSE_PLAN, TAB_GROUP,
		EXTERNAL_URL;

		private final String url;
		private final String parameter;

		private Type() {
			this((String) null, (String) null);
		}

		private Type(String url, String parameter) {
			this.url = url;
			this.parameter = parameter;
		}

		public String toUrl(String id) {
			return this.parameter == null ? this.url : this.url + "?" + this.parameter + "=" + id;
		}
	}
}
