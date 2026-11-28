package com.varicent.workflow.dao;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.varicent.common.payee.domain.Payee;
import com.varicent.workflow.domain.WorkflowObject;

public interface WorkflowDao {
	boolean canAdjust(String var1);

	Set<String> getAuthorizedGroupIds();

	Set<String> getAuthorizedPayeeIds(String var1);

	Set<String> getAuthorizedPlanIds();

	Set<Payee> getPayeesByGroup(int var1);

	List<Integer> getGroupsByPayee(String var1);

	WorkflowObject getWorkflowObject(int var1, WorkflowObject.Type var2);

	Map<Integer, Integer> getWebReportIdWorkflowIdMap();

	Map<Integer, Integer> getWebFormIdWorkflowIdMap();
}
