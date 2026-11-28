package com.varicent.reporting.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.jdbc.core.RowMapper;

import com.varicent.reporting.domain.CompPlan;
import com.varicent.reporting.domain.PulseSetting;

public class PulseMapper {
	private static final RowMapper<CompPlan> pulseMapper = new RowMapper<CompPlan>() {
		@Override
		public CompPlan mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new CompPlan(rs.getString("ID"), rs.getString("Name"),
					new PulseSetting(rs.getString("SettingID"), rs.getString("CalendarID"),
							rs.getString("CalendarLevel"), rs.getDate("CalendarStartDate"),
							rs.getDate("CalendarEndDate")));
		}
	};

	public static RowMapper<CompPlan> getPulseMapper() {
		return pulseMapper;
	}
}
