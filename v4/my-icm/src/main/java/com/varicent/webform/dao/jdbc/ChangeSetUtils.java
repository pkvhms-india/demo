package com.varicent.webform.dao.jdbc;

import java.sql.DataTruncation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;

public class ChangeSetUtils {
	public static UpdateDefinition generateUpdateDef(TableDefinition tableDef, Map<String, String> changedCols,
			Map<String, Object> unchangedCol) throws IllegalValueException {
		String table = tableDef.getName();
		UpdateDefinition update = new UpdateDefinition(table);

		for (String col : changedCols.keySet()) {
			update.set(tableDef.getColumn(col), changedCols.get(col));
		}

		for (String col : unchangedCol.keySet()) {
			Object val = unchangedCol.get(col);
			if (val == null) {
				update.newNullConstraint(table, col, true);
			} else {
				update.newConstraint(table, col, Constraint.Operator.Equals, val);
			}
		}

		return update;
	}

	public static Map<String, Object> getKeyCols(List<ColumnDefinition> colDefs, List<Object> dataRow) {
		Map<String, Object> map = new HashMap();

		for (int i = 0; i < colDefs.size(); ++i) {
			ColumnDefinition colDef = colDefs.get(i);
			if (colDef.isKey()) {
				map.put(colDef.getName(), dataRow.get(i));
			}
		}

		return map;
	}

	public static Map<String, Object> getUnchangedCols(List<ColumnDefinition> colDefs, Map<String, String> changedCols,
			List<Object> dataRow) {
		Map<String, Object> unchangedCol = new HashMap();

		for (int i = 0; i < colDefs.size(); ++i) {
			ColumnDefinition colDef = colDefs.get(i);
			if (!changedCols.containsKey(colDef.getName())) {
				unchangedCol.put(colDef.getName(), dataRow.get(i));
			}
		}

		return unchangedCol;
	}

	public static void handleDataIntegrityException(DataIntegrityViolationException e) throws DataSubmitException {
		if (DataTruncation.class.isInstance(e.getCause())) {
			throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_TRUNCATION, new Object[0]));
		} else {
			throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INTEGRITY, new Object[0]));
		}
	}

	public static String getWFBufferTable(String table) {
		return "_WFDE_" + table;
	}
}
