package com.varicent.webform.dao.jdbc;

import java.awt.Color;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.xml.stream.XMLStreamException;

import org.springframework.jdbc.core.RowMapper;

import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.xml.SourceDefinitionParser;
import com.varicent.common.ui.domain.CellFont;
import com.varicent.common.ui.domain.CellStyle;
import com.varicent.core.util.Entry;
import com.varicent.webform.domain.ColumnOptions;
import com.varicent.webform.domain.InputRule;
import com.varicent.webform.domain.ResourceType;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.WebFormFilter;
import com.varicent.webform.domain.WebFormResource;
import com.varicent.webform.domain.ui.CellSpan;
import com.varicent.webform.domain.ui.WebFormCellStyle;

class WebFormMapper {
	private static final RowMapper<CellSpan> cellSpanMapper = new RowMapper<CellSpan>() {
		@Override
		public CellSpan mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new CellSpan(rs.getInt("Row"), rs.getInt("ColumnStart"), rs.getInt("ColumnEnd"));
		}
	};
	private static final RowMapper<ColumnOptions> columnOptionsMapper = new RowMapper<ColumnOptions>() {
		@Override
		public ColumnOptions mapRow(ResultSet rs, int rowNumber) throws SQLException {
			ColumnOptions options = new ColumnOptions(rs.getInt("ElementID"), rs.getInt("Index"));
			options.setRequired(rs.getInt("Required") > 0);
			options.setWidth(rs.getInt("Width"));
			return options;
		}
	};
	private static final RowMapper<WebFormDefinition> definitionMapper = new RowMapper<WebFormDefinition>() {
		@Override
		public WebFormDefinition mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WebFormDefinition(rs.getInt("WebFormID"), rs.getString("Name"));
		}
	};
	private static final RowMapper<WebFormFilter> filterMapper = new RowMapper<WebFormFilter>() {
		@Override
		public WebFormFilter mapRow(ResultSet rs, int rowNumber) throws SQLException {
			SourceDefinition source;
			try {
				source = SourceDefinitionParser.getSourceDefinition(rs.getString("Query"));
			} catch (XMLStreamException e) {
				throw new RuntimeException(e);
			}

			return new WebFormFilter(rs.getInt("FilterID"), rs.getString("Name"),
					WebFormFilter.FilterType.values()[rs.getInt("Type")],
					WebFormFilter.Operator.values()[rs.getInt("Operator")],
					WebFormFilter.Display.values()[rs.getInt("Display")], source);
		}
	};
	private static final RowMapper<WebFormFilter> elementFilterMapper = new RowMapper<WebFormFilter>() {
		@Override
		public WebFormFilter mapRow(ResultSet rs, int rowNumber) throws SQLException {
			SourceDefinition source;
			try {
				source = SourceDefinitionParser.getSourceDefinition(rs.getString("Query"));
			} catch (XMLStreamException e) {
				throw new RuntimeException(e);
			}

			return new WebFormFilter(rs.getInt("FilterID"), rs.getString("Name"),
					WebFormFilter.FilterType.values()[rs.getInt("Type")],
					WebFormFilter.Operator.values()[rs.getInt("Operator")],
					WebFormFilter.Display.values()[rs.getInt("Display")], source, rs.getInt("ElementID"),
					rs.getString("SourceTable"), rs.getString("SourceColumn"));
		}
	};
	private static final RowMapper<WebFormResource> resourceMapper = new RowMapper<WebFormResource>() {
		@Override
		public WebFormResource mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WebFormResource(rs.getInt("ElementID"), rs.getInt("Row"), rs.getInt("Column"),
					WebFormMapper.styleMapper.mapRow(rs, rowNumber), rs.getString("Name"), rs.getString("Location"),
					ResourceType.values()[rs.getInt("Type")]);
		}
	};
	private static final RowMapper<InputRule> ruleMapper = new RowMapper<InputRule>() {
		@Override
		public InputRule mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new InputRule(rs.getInt("RuleID"), rs.getInt("ElementID"), rs.getString("TableName"),
					rs.getString("ColumnName"), InputRule.Operator.toOperator(rs.getString("Operator")),
					InputRule.Type.values()[rs.getInt("Type")], rs.getString("Value"));
		}
	};
	private static final RowMapper<WebFormCellStyle> styleMapper = new RowMapper<WebFormCellStyle>() {
		@Override
		public WebFormCellStyle mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WebFormCellStyle(rs.getInt("StyleID"),
					new CellFont(rs.getString("FontFamily"), rs.getFloat("Size"), rs.getShort("Style")),
					new Color(rs.getInt("R"), rs.getInt("G"), rs.getInt("B")),
					new Color(rs.getInt("BR"), rs.getInt("BG"), rs.getInt("BB")),
					CellStyle.Alignment.values()[rs.getInt("Alignment")]);
		}
	};
	private static final RowMapper<Entry<Integer, String>> webFormNameMapper = new RowMapper<Entry<Integer, String>>() {
		@Override
		public Entry<Integer, String> mapRow(ResultSet rs, int rowNumber) throws SQLException {
			Integer id = rs.getInt("WebFormID");
			String name = rs.getString("Name");
			return new Entry<>(id, name);
		}
	};

	public static RowMapper<CellSpan> getCellSpanMapper() {
		return cellSpanMapper;
	}

	public static RowMapper<ColumnOptions> getColumnOptionsMapper() {
		return columnOptionsMapper;
	}

	public static RowMapper<WebFormDefinition> getDefinitionMapper() {
		return definitionMapper;
	}

	public static RowMapper<WebFormFilter> getFilterMapper() {
		return filterMapper;
	}

	public static RowMapper<WebFormFilter> getElementFilterMapper() {
		return elementFilterMapper;
	}

	public static RowMapper<WebFormResource> getResourceMapper() {
		return resourceMapper;
	}

	public static RowMapper<InputRule> getRuleMapper() {
		return ruleMapper;
	}

	public static RowMapper<WebFormCellStyle> getStyleMapper() {
		return styleMapper;
	}

	public static RowMapper<Entry<Integer, String>> getWebFormNameMapper() {
		return webFormNameMapper;
	}

	private WebFormMapper() {
	}
}
