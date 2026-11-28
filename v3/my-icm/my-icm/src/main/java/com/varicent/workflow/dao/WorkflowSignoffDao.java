package com.varicent.workflow.dao;

import java.util.List;

import com.varicent.common.payee.domain.Payee;
import com.varicent.workflow.domain.WorkflowSignoff;

public interface WorkflowSignoffDao {
	List<Integer> approve(int var1, int var2);

	boolean isSignoffComplete(int var1);

	List<Payee> getAssignedMembers(int var1, int var2);

	List<WorkflowSignoff> getAssignedSignoffs();

	List<WorkflowSignoff> getSignoffLog();

	WorkflowSignoff getSignoffNode(int var1, int var2);
}
