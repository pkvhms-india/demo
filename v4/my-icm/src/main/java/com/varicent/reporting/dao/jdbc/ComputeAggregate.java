package com.varicent.reporting.dao.jdbc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import com.varicent.common.time.domain.TimePeriod;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.core.util.Converter;
import com.varicent.reporting.domain.AggregateTransformationConfig;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Scope;

public class ComputeAggregate extends BaseQuerySource implements ILazyLoadedAction {
	public static final String XmlNodeName = "ComputeAggregate";
	private final String name;
	private final String dependency;
	private final ExpressionEvaluator expr;
	private final List<String> partitions;
	private final String timePartition;
	private final String level;
	private final String timeId;
	private final Date endDate;
	private final Date startDate;
	private final List<String> variables;

	public ComputeAggregate(String name, String dependency, ExpressionEvaluator expr, List<String> partitions,
			String timePartition, String level, List<String> variables, String timeId, Date startDate, Date endDate) {
		this.name = name;
		this.dependency = dependency;
		this.expr = expr;
		this.partitions = partitions;
		this.timePartition = timePartition;
		this.level = level;
		this.variables = variables;
		this.timeId = timeId;
		this.startDate = startDate;
		this.endDate = endDate;
	}

	@Override
	public void execute(Scope scope) {
		scope.AddActionParameterDependency(this.name, this.variables);
		scope.AddActionParameterDependency(this.name, scope.getActionParameterDependency(this.dependency));
		scope.add(this.name, this);
	}

	@Override
	public void forceExecute(Scope scope) throws ReportOverLimitException {
		boolean total = this.isTotalOp;
		boolean paged = this.paginated;
		if (this.pageSize > 1 && this.paginated) {
			paged = false;
		}

		if (this.isTotalOp) {
			total = false;
			paged = false;
		}

		DataTable table = scope.getDataTable(this.dependency, paged, this.startLine, this.pageSize, total).copy();
		DataTable resultTable = this.createAggregateTable(scope, table);
		this.applySort(resultTable, scope);
		if (resultTable != null) {
			if (this.isTotalOp) {
				resultTable = resultTable.getTotalTable();
			} else if (this.paginated) {
				resultTable = resultTable.copy(this.startLine - 1, this.startLine - 1 + this.pageSize);
			}

			scope.add(this.name, resultTable);
		} else {
			scope.add(this.name, table);
		}
	}

	private void applySort(DataTable resultTable, Scope scope) {
		if (this.columnToSortBy != null && this.columnToSortBy.size() != 0) {
			resultTable.sort(this.columnToSortBy, scope.getCalendars());
		}
	}

	private DataTable createAggregateTable(Scope scope, DataTable table) throws ReportOverLimitException {
		if (AggregateTransformationConfig.limitEnabled()
				&& table.getRows().size() >= AggregateTransformationConfig.getRowLimit()) {
			throw new ReportOverLimitException();
		} else {
			List<String> sortList = new ArrayList(this.partitions);
			if (this.timePartition != null) {
				sortList.add(this.timePartition);
			}

			table.sort(sortList, false);
			DataTable resultTable = new DataTable(this.name);
			if (this.timePartition != null) {
				resultTable.addColumn(this.level, 12);
			}

			for (String partition : this.partitions) {
				if (table.getColumn(partition) != null) {
					resultTable.addColumn(partition, table.getColumn(partition).getType());
				}
			}

			resultTable.addColumn("Value", 3);
			if (table.getRows().size() == 0) {
				return resultTable;
			} else {
				PartitionComputer comp;
				if (this.timePartition == null) {
					comp = new PartitionComputer(table, this.partitions, this.expr, this.variables);
				} else {
					comp = new PartitionComputer(table, this.partitions, this.expr, this.variables, this.timePartition,
							this.level, scope.getCalendar(this.timeId), this.startDate, this.endDate);
				}

				while (comp.hasPartitions()) {
					DataRow newRow = new DataRow();

					for (String value : comp.getCurrentPartition()) {
						newRow.add(value);
					}

					newRow.add(comp.calculatePartition());
					resultTable.addRow(newRow);
				}

				return resultTable;
			}
		}
	}

	private static class PartitionComputer {
		private final DataTable table;
		private final List<String> partitions;
		private final String timePartition;
		private final ExpressionEvaluator expr;
		private final List<String> variables;
		private final String level;
		private final List<TimePeriod> calendar;
		private final Date startDate;
		private final Date endDate;
		private int rowIndex;
		private List<Object> currentPartition;

		public PartitionComputer(DataTable table, List<String> partitions, ExpressionEvaluator evaluator,
				List<String> variables) {
			this(table, partitions, evaluator, variables, (String) null, (String) null, (List) null, new Date(),
					new Date());
		}

		public PartitionComputer(DataTable table, List<String> partitions, ExpressionEvaluator expr,
				List<String> variables, String timePartition, String level, List<TimePeriod> calendar, Date startDate,
				Date endDate) {
			this.rowIndex = 0;
			this.table = table;
			this.partitions = partitions;
			this.timePartition = timePartition;
			this.expr = expr;
			this.variables = variables;
			this.calendar = calendar;
			this.level = level;
			this.currentPartition = new ArrayList();
			this.startDate = startDate;
			this.endDate = endDate;
			if (timePartition != null) {
				String partition = "";
				String currentPeriod = this.FindNextPeriodInSource();
				if (currentPeriod == null) {
					return;
				}

				this.currentPartition.add(currentPeriod);
			}

			for (String part : partitions) {
				this.currentPartition.add(table.getObject(this.rowIndex, part));
			}

		}

		private String FindNextPeriodInSource() {
			Date date = null;

			String currentPeriod;
			for (currentPeriod = null; this.rowIndex < this.table.getRows().size(); ++this.rowIndex) {
				Object obj = this.table.getRow(this.rowIndex).getObject(this.table.getColumnIndex(this.timePartition));
				if (obj instanceof Date) {
					date = (Date) obj;
					if (date != null && this.InRange(date)) {
						currentPeriod = this.getPeriodName(date);
					}
				}

				if (currentPeriod != null) {
					return currentPeriod;
				}
			}

			return currentPeriod;
		}

		private boolean InRange(Date date) {
			if (date == null) {
				return false;
			} else {
				Calendar start = Calendar.getInstance();
				start.setTime(this.startDate);
				Calendar end = Calendar.getInstance();
				end.setTime(this.endDate);
				Calendar current = Calendar.getInstance();
				current.setTime(date);
				start.get(5);
				if (current.after(start) && current.before(end)) {
					return true;
				} else if (current.get(5) == start.get(5) && current.get(2) == start.get(2)
						&& current.get(1) == start.get(1)) {
					return true;
				} else {
					return current.get(5) == end.get(5) && current.get(2) == end.get(2) && current.get(1) == end.get(1);
				}
			}
		}

		public BigDecimal calculatePartition() {
			BigDecimal result = null;
			this.expr.reset();

			for (int rowCount = this.table.getRows().size(); this.rowIndex < rowCount; ++this.rowIndex) {
				int i = 0;
				List<Object> partition = new ArrayList();
				if (this.timePartition != null) {
					String part = "";
					String currentPeriod = null;
					currentPeriod = this.FindNextPeriodInSource();
					if (currentPeriod == null) {
						return result;
					}

					partition.add(currentPeriod);
				}

				for (String part : this.partitions) {
					partition.add(this.table.getObject(this.rowIndex, part));
				}

				if (!this.listEquals(partition, this.currentPartition)) {
					this.currentPartition = partition;
					break;
				}

				for (String variable : this.variables) {
					String var = variable.split("\\.")[1];
					Object numObj = this.table.getObject(this.rowIndex, var);
					BigDecimal value;
					if (numObj instanceof BigDecimal) {
						value = (BigDecimal) numObj;
					} else if (numObj instanceof Date) {
						BigDecimal milliInDay = new BigDecimal(86400000);
						value = Converter.ConvertToBigDecimal(((Date) numObj).getTime());
						value = value.divide(milliInDay, 6);
					} else if (numObj == null) {
						value = null;
					} else {
						int intValue = (Integer) numObj;
						value = new BigDecimal(intValue);
					}

					this.expr.setValue(i++, value);
				}

				result = this.expr.evaluate();
			}

			return result;
		}

		public List<String> getCurrentPartition() {
			List<String> partitions = new ArrayList();

			for (Object value : this.currentPartition) {
				if (value == null) {
					partitions.add("");
				} else {
					partitions.add(value.toString());
				}
			}

			return partitions;
		}

		public boolean hasPartitions() {
			return this.rowIndex < this.table.getRows().size();
		}

		public boolean listEquals(List<Object> list1, List<Object> list2) {
			if (list1.size() != list2.size()) {
				return false;
			} else {
				int i = 0;

				for (int n = list1.size(); i < n; ++i) {
					if (list1.get(i) != null || list2.get(i) != null) {
						if (list1.get(i) == null || list2.get(i) == null
								|| !list1.get(i).toString().equals(list2.get(i).toString())) {
							return false;
						}
					}
				}

				return true;
			}
		}

		private String getPeriodName(Date date) {
			if (date == null) {
				return null;
			} else {
				for (TimePeriod period : this.calendar) {
					if (period.getLevel().equals(this.level) && period.getStarting().getTime() <= date.getTime()
							&& date.getTime() <= period.getEnding().getTime()) {
						return period.getName();
					}
				}

				return null;
			}
		}
	}
}
