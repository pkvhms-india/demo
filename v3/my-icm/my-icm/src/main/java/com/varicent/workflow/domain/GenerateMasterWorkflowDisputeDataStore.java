package com.varicent.workflow.domain;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SourceDefinition;

public class GenerateMasterWorkflowDisputeDataStore {
	private static String WorkflowDisputeTableTableName = "WorkflowDispute";

	public static SourceDefinition GenerateMasterWorkflowDisputeDS() {
		String getStatus = "case when [" + WorkflowDisputeTableTableName + "].[Status]=0 then '"
				+ GenerateMasterWorkflowDisputeDataStore.Status.OPEN + "'";
		getStatus = getStatus + " when [" + WorkflowDisputeTableTableName + "].[Status]=1 then '"
				+ GenerateMasterWorkflowDisputeDataStore.Status.INVALID + "'";
		getStatus = getStatus + " when [" + WorkflowDisputeTableTableName + "].[Status]=2 then '"
				+ GenerateMasterWorkflowDisputeDataStore.Status.FIXED + "'";
		getStatus = getStatus + " when [" + WorkflowDisputeTableTableName + "].[Status]=3 then '"
				+ GenerateMasterWorkflowDisputeDataStore.Status.CLOSED + "' end";
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		query.select(WorkflowDisputeTableTableName, "DisputeID", "DisputeID_");
		query.select(WorkflowDisputeTableTableName, "Status", "Status_");
		query.select(WorkflowDisputeTableTableName, "Creator", "Submitter_");
		query.select(WorkflowDisputeTableTableName, "Assignee", "Assignee_");
		query.select(WorkflowDisputeTableTableName, "Created", "Created_");
		query.select(WorkflowDisputeTableTableName, "Updated", "Updated_");
		query.select("ClosedWorkflowDispute", "Closed", "Closed_");
		query.select(WorkflowDisputeTableTableName, "CategoryID", "Category_");
		query.selectCustom(getStatus, "StatusName_");
		Join join = new Join("ClosedWorkflowDispute", Join.Type.LEFT);
		join.newConstraint(WorkflowDisputeTableTableName, "DisputeID", Constraint.Operator.Equals,
				"ClosedWorkflowDispute", "DisputeID");
		query.joinWith(join);
		SourceDefinition sd = new SourceDefinition(query);
		return sd;
	}

	public static Integer GetID() {
		return -2;
	}

	public static enum Status {
		OPEN, INVALID, FIXED, CLOSED;
	}
}
