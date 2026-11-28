package com.varicent.reporting.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.util.Assert;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.domain.SubQueryConstraint;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.support.DataStoreSourceMapper;
import com.varicent.core.database.support.PortSourceMapper;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.LiteralConstraint;
import com.varicent.reporting.domain.ScalarConstraint;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.domain.ScopeConstraint;
import com.varicent.reporting.domain.ValueScalar;

public class GroupScalarFetch implements IAction, IConcertMetricAction {
	public static final String XmlNodeName = "GroupScalarFetch";
	private final JdbcOperations operations;
	private final ValueScalar[] valueScalars;
	private final SchemaDao schemaDao;
	private final ConcurrencyDao concurrencyDao;
	private final Set<String> scalarsFromParameters;
	private final RowMapper<Scalar> scalarMapper = new RowMapper<Scalar>() {
		@Override
		public Scalar mapRow(ResultSet rs, int rowNumber) throws SQLException {
			String name = rs.getString("Name");
			int type = rs.getInt("type");
			if (type == Scope.Type.DECIMAL.ordinal()) {
				return GroupScalarFetch.this.new Scalar(name, Scope.Type.DECIMAL, rs.getBigDecimal("decimal"));
			} else if (type == Scope.Type.STRING.ordinal()) {
				return GroupScalarFetch.this.new Scalar(name, Scope.Type.STRING, rs.getString("string"));
			} else {
				Assert.state(type == Scope.Type.DATE.ordinal());
				return GroupScalarFetch.this.new Scalar(name, Scope.Type.DATE, rs.getDate("DateTime"));
			}
		}
	};

	public GroupScalarFetch(SchemaDao schemaDao, ConcurrencyDao concurrencyDao, DataSource ds,
			ValueScalar[] valueScalars) {
		this.operations = Database.getOperations(ds);
		this.valueScalars = valueScalars;
		this.schemaDao = schemaDao;
		this.concurrencyDao = concurrencyDao;
		this.scalarsFromParameters = new HashSet();
	}

	@Override
	public boolean execute(Scope scope, String sourceName) throws ReportOverLimitException {
		for (Scalar scalar : new DBScalars(this.schemaDao, this.concurrencyDao, scope)) {
			if (!scope.containsSource(scalar.Name)) {
				this.executeScalar(scope, scalar);
			}

			if (scalar.Name.equals(sourceName)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public void execute(Scope scope) throws ReportOverLimitException {
		for (Scalar scalar : new DBScalars(this.schemaDao, this.concurrencyDao, scope)) {
			if (!scope.containsSource(scalar.Name)) {
				this.executeScalar(scope, scalar);
			}
		}

	}

	void executeScalar(Scope scope, Scalar scalar) {
		if (scalar.Value == null) {
			scope.addNull(scalar.Name, scalar.Type, this.scalarsFromParameters.contains(scalar.Name));
		} else {
			scope.add(scalar.Name, scalar.Type, scalar.Value, this.scalarsFromParameters.contains(scalar.Name));
		}

	}

	private class Scalar {
		public final String Name;
		public final Scope.Type Type;
		public final Object Value;

		public Scalar(String name, Scope.Type type, Object value) {
			this.Name = name;
			this.Type = type;
			this.Value = value;
		}
	}

	class DBScalars implements Iterable<Scalar> {
		private final QueryBuilder qb = Database.getQueryBuilder();
		private final int BufferSize = 5;
		private final Scope scope;
		private final SchemaDao schemaDao;
		private final ConcurrencyDao concurrencyDao;

		public DBScalars(SchemaDao schemaDao, ConcurrencyDao concurrencyDao, Scope scope) {
			this.scope = scope;
			this.concurrencyDao = concurrencyDao;
			this.schemaDao = schemaDao;
		}

		@Override
		public Iterator<Scalar> iterator() {
			final Queue<Scalar> buffer = new LinkedList();
			final Queue<ValueScalar> valueScalarsQueue = new LinkedList();
			valueScalarsQueue.addAll(Arrays.asList(GroupScalarFetch.this.valueScalars));
			return new Iterator<Scalar>() {
				private Scalar lookahead = null;

				@Override
				public boolean hasNext() {
					if (this.lookahead == null) {
						this.lookahead = this.next();
					}

					return this.lookahead != null;
				}

				@Override
				public Scalar next() {
					Scalar result;
					if (this.lookahead != null) {
						result = this.lookahead;
						this.lookahead = null;
					} else if (buffer.size() > 0) {
						result = buffer.poll();
					} else {
						if (valueScalarsQueue.size() <= 0) {
							return null;
						}

						Collection<ValueScalar> scalarsToPull = new ArrayList(5);

						ValueScalar scalarToPull;
						for (int i = 0; i < 5 && (scalarToPull = valueScalarsQueue.poll()) != null; ++i) {
							scalarsToPull.add(scalarToPull);
						}

						Iterable<Scalar> bufferedScalar;
						try {
							QueryDefinition qd = this.getScalarQuery(scalarsToPull);
							qd = PortSourceMapper.mapQuery(qd, DBScalars.this.scope.getPorts(),
									DBScalars.this.scope.getPortResolver());
							if (!DBScalars.this.scope.hasBufferTablesIsKnown()) {
								List<String> buffers = QuerySourceFetch
										.getGlobalActionBufferRecords(GroupScalarFetch.this.operations);
								buffers.addAll(QuerySourceFetch
										.getPendingWorkflowBufferRecords(GroupScalarFetch.this.operations));
								DBScalars.this.scope.setBufferTables(buffers);
							}

							ReportBufferMerger merger = new ReportBufferMerger(DBScalars.this.schemaDao,
									DBScalars.this.concurrencyDao, DBScalars.this.scope.getPorts(),
									GroupScalarFetch.this.operations, DBScalars.this.scope.getBufferTables());
							merger.mergeWithBufferUpdate(qd);
							String query = DBScalars.this.qb.toSql(qd);
							bufferedScalar = GroupScalarFetch.this.operations.query(query,
									GroupScalarFetch.this.scalarMapper);
						} catch (DataAccessException ex) {
							throw new InvalidWebReportException(ex);
						}

						Iterator<Scalar> bufferedItr = bufferedScalar.iterator();
						result = bufferedItr.next();

						while (bufferedItr.hasNext()) {
							Scalar b = bufferedItr.next();
							buffer.add(b);
						}
					}

					return result;
				}

				@Override
				public void remove() {
					throw new UnsupportedOperationException();
				}

				private QueryDefinition getScalarQuery(Iterable<ValueScalar> scalarsToPull) {
					try {
						QueryDefinition qd = null;

						for (ValueScalar scalar : scalarsToPull) {
							String name = scalar.getName();
							String table = scalar.getTable();
							String valueColumn = scalar.getValueColumn();
							String type = scalar.getType();
							QueryDefinition query = new QueryDefinition(table);
							QueryDefinition subQuery = new QueryDefinition(table);
							if (DataStoreSourceMapper.isDataStore(table)) {
								int id = DataStoreSourceMapper.getID(table);
								SourceDefinition sourceDef = DBScalars.this.scope.getDataStoreMap().get(id);
								QueryDefinition dataStoreQuery = sourceDef.getQuery();
								dataStoreQuery = DataStoreSourceMapper.mapQuery(dataStoreQuery,
										DBScalars.this.scope.getDataStoreMap());
								query = new QueryDefinition(dataStoreQuery, table);
								subQuery = new QueryDefinition(dataStoreQuery, table);
							}

							QueryDefinition nullScalar = new QueryDefinition();
							nullScalar.select(new Literal(Literal.Type.STRING, name), "Name");
							nullScalar.select(new Literal(Literal.Type.NULL, (Object) null), "decimal");
							nullScalar.select(new Literal(Literal.Type.NULL, (Object) null), "string");
							nullScalar.select(new Literal(Literal.Type.NULL, (Object) null), "DateTime");
							query.select(Literal.newLiteral(name), "Name");
							subQuery.select(Literal.newLiteral(name), "Name");
							if (type.equals("System.Decimal")) {
								query.select(table, valueColumn, "decimal");
								query.select(Literal.newNullLiteral(), "string");
								query.select(Literal.newNullLiteral(), "DateTime");
								query.select(Literal.newLiteral(Scope.Type.DECIMAL.ordinal()), "type");
								subQuery.select(table, valueColumn, "decimal");
								subQuery.select(Literal.newNullLiteral(), "string");
								subQuery.select(Literal.newNullLiteral(), "DateTime");
								nullScalar.select(Literal.newLiteral(Scope.Type.DECIMAL.ordinal()), "type");
							} else if (type.equals("System.String")) {
								query.select(Literal.newNullLiteral(), "decimal");
								query.select(table, valueColumn, "string");
								query.select(Literal.newNullLiteral(), "DateTime");
								query.select(Literal.newLiteral(Scope.Type.STRING.ordinal()), "type");
								subQuery.select(Literal.newNullLiteral(), "decimal");
								subQuery.select(table, valueColumn, "string");
								subQuery.select(Literal.newNullLiteral(), "DateTime");
								nullScalar.select(Literal.newLiteral(Scope.Type.STRING.ordinal()), "type");
							} else {
								Assert.state(type.equals("System.DateTime"));
								query.select(Literal.newNullLiteral(), "decimal");
								query.select(Literal.newNullLiteral(), "string");
								query.select(table, valueColumn, "DateTime");
								query.select(Literal.newLiteral(Scope.Type.DATE.ordinal()), "type");
								subQuery.select(Literal.newNullLiteral(), "decimal");
								subQuery.select(Literal.newNullLiteral(), "string");
								subQuery.select(table, valueColumn, "DateTime");
								nullScalar.select(Literal.newLiteral(Scope.Type.DATE.ordinal()), "type");
							}

							ScalarConstraint[] constraints = scalar.getConstraints();

							for (ScalarConstraint constraint : constraints) {
								String conType = constraint.getType();
								String conColumn = constraint.getColumn();
								if (conType.equals("Literal")) {
									Literal literal = ((LiteralConstraint) constraint).getLiteral();
									query.addConstraint(Constraint.newConstraint(table, conColumn,
											Constraint.Operator.Equals, literal.getValue()));
									subQuery.addConstraint(Constraint.newConstraint(table, conColumn,
											Constraint.Operator.Equals, literal.getValue()));
								} else {
									String variable = ((ScopeConstraint) constraint).getScopeValue();
									if (!DBScalars.this.scope.isNull(variable)
											&& !DBScalars.this.scope.isNullDate(variable)) {
										if (DBScalars.this.scope.getType(variable).equals(Scope.Type.DATE)) {
											query.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getDateTime(variable));
											subQuery.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getDateTime(variable));
										} else if (DBScalars.this.scope.getType(variable).equals(Scope.Type.DECIMAL)) {
											query.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getDecimal(variable));
											subQuery.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getDecimal(variable));
										} else {
											Assert.state(
													DBScalars.this.scope.getType(variable).equals(Scope.Type.STRING));
											query.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getString(variable));
											subQuery.newConstraint(table, conColumn, Constraint.Operator.Equals,
													DBScalars.this.scope.getString(variable));
										}
									} else {
										query.newNullConstraint(table, conColumn, true);
										subQuery.newNullConstraint(table, conColumn, true);
									}

									if (conType.equals("Parameter")
											|| DBScalars.this.scope.isValFromScalarParameter(variable)) {
										GroupScalarFetch.this.scalarsFromParameters.add(name);
									}
								}
							}

							SubQueryConstraint subQueryConstraint = new SubQueryConstraint(
									SubQueryConstraint.Operator.NotExists, subQuery);
							nullScalar.addConstraint(subQueryConstraint);
							query.union(nullScalar);
							if (qd == null) {
								qd = query;
							} else {
								qd.union(query);
							}
						}

						return qd;
					} catch (Exception e) {
						throw new RuntimeException(e);
					}
				}
			};
		}
	}
}
