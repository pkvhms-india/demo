package com.varicent.security.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.apache.commons.lang.StringEscapeUtils;
import org.joda.time.DateTime;
import org.joda.time.Days;
import org.joda.time.chrono.ISOChronology;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Repository;

import com.varicent.common.config.dao.ConfigDao;
import com.varicent.common.payee.domain.Payee;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.CustomConstraint;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.core.context.VaricentContext;
import com.varicent.core.database.Database;
import com.varicent.security.domain.UserAccount;
import com.varicent.security.domain.UserRole;

@Repository("userService")
public class JdbcUserDetailsDaoImpl implements UserDetailsService {
	private final ConfigDao configDao;
	private final RowMapper<UserAccount> userMapper = new RowMapper<UserAccount>() {
		@Override
		public UserAccount mapRow(ResultSet rs, int rowNumber) throws SQLException {
			Timestamp passwordLastChange = rs.getTimestamp("PasswordLastChanged");
			Timestamp lastLogin = rs.getTimestamp("LastLogin");
			Timestamp created = rs.getTimestamp("Created");
			Timestamp lastPrompt = rs.getTimestamp("LastPasswordExpirePrompt");
			if (passwordLastChange == null) {
				passwordLastChange = created;
			}

			List<GrantedAuthority> userAuthorities = new ArrayList();
			userAuthorities.add(new SimpleGrantedAuthority(UserRole.ROLE_USER.toString()));
			userAuthorities.add(new SimpleGrantedAuthority(UserRole.ROLE_LOCAL.toString()));
			String payeeId = rs.getString("PayeeID_");
			Boolean passwordCanExpire = JdbcUserDetailsDaoImpl.this.isPasswordExpiryEnabled(payeeId);
			if (rs.getInt("ChangePasswordOnNextLogin") == 0 && (!passwordCanExpire
					|| !JdbcUserDetailsDaoImpl.this.passwordExpired(created, lastLogin, passwordLastChange, payeeId))) {
				if (passwordCanExpire && JdbcUserDetailsDaoImpl.this.shouldPromptForPasswordExpiring(created, lastLogin,
						passwordLastChange, lastPrompt, payeeId)) {
					userAuthorities.add(new SimpleGrantedAuthority(UserRole.ROLE_PASSWORD_EXPIRING.toString()));
				}
			} else {
				userAuthorities.add(new SimpleGrantedAuthority(UserRole.ROLE_PASSWORD_CHANGE.toString()));
			}

			return new UserAccount(rs.getString("Email_"), rs.getString("Password"), rs.getString("Salt"),
					new Payee(rs.getString("PayeeID_"), rs.getString("Name_"), rs.getString("Email_")), lastLogin,
					rs.getInt("Locked") == 0, passwordLastChange, userAuthorities);
		}
	};
	private final JdbcOperations operations;

	private int getEncryptionVersion(String payeeID) {
		QueryDefinition query = new QueryDefinition("WebPassword");
		query.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeID);
		query.select("WebPassword", "EncryptionVersion");
		query.orderBy("WebPassword", "ID", true);
		query.limitTo(1);
		QueryBuilder qb = Database.getQueryBuilder();
		return (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
	}

	private boolean isPasswordExpiryEnabled(String payeeID) {
		String groupTable = "WorkflowGroup";
		String idColumn = "ID";
		QueryDefinition qd = new QueryDefinition(groupTable);
		qd.selectCount();
		String memberTable = "WorkflowGroupMember";
		Join memberJoin = new Join(memberTable, Join.Type.INNER);
		memberJoin.newConstraint(groupTable, idColumn, Constraint.Operator.Equals, memberTable, "GroupID");
		qd.joinWith(memberJoin);
		qd.newConstraint(memberTable, "PayeeID", Constraint.Operator.Equals, payeeID);
		qd.newConstraint(groupTable, "PasswordExpiryEnabled", Constraint.Operator.Equals, 1);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(qd), Integer.class) > 0;
	}

	private boolean passwordExpired(Timestamp created, Timestamp lastLogin, Timestamp passwordLastChange,
			String payeeID) {
		boolean changePasswordOnFirstLogin = Boolean
				.valueOf(this.configDao.getValue(ConfigDao.Key.CHANGE_WEB_PASSWORD_ON_FIRST_LOGIN));
		int encryptionVersion = this.getEncryptionVersion(payeeID);
		if (encryptionVersion < 3) {
			return true;
		} else if (lastLogin == null && changePasswordOnFirstLogin) {
			return true;
		} else {
			int webPasswordLifespan = this.configDao.getIntValue(ConfigDao.Key.WEB_PASSWORD_LIFESPAN);
			DateTime currentUTCTime = new DateTime(ISOChronology.getInstance());
			DateTime lastChangedUTCTime = new DateTime(passwordLastChange == null ? created : passwordLastChange);
			Days daysElapsed = Days.daysBetween(lastChangedUTCTime, currentUTCTime);
			return daysElapsed.getDays() >= webPasswordLifespan;
		}
	}

	private boolean shouldPromptForPasswordExpiring(Timestamp created, Timestamp lastLogin,
			Timestamp passwordLastChange, Timestamp lastPrompt, String payeeID) {
		int webPasswordLifespan = this.configDao.getIntValue(ConfigDao.Key.WEB_PASSWORD_LIFESPAN);
		int webPasswordExpirePromptStart = this.configDao
				.getIntValue(ConfigDao.Key.WEB_PASSWORD_EXPIRE_PROMPT_DAYS_BEFORE);
		int webPasswordExpirePromptFrequency = this.configDao
				.getIntValue(ConfigDao.Key.WEB_PASSWORD_EXPIRE_PROMPT_FREQUENCY);
		if (webPasswordExpirePromptStart <= 0) {
			return false;
		} else {
			DateTime currentUTCTime = new DateTime(ISOChronology.getInstance());
			DateTime lastChangedUTCTime = new DateTime(passwordLastChange == null ? created : passwordLastChange);
			Days daysElapsed = Days.daysBetween(lastChangedUTCTime, currentUTCTime);
			if (daysElapsed.getDays() >= webPasswordLifespan - webPasswordExpirePromptStart) {
				if (lastPrompt == null) {
					return true;
				} else {
					daysElapsed = Days.daysBetween(new DateTime(lastPrompt), currentUTCTime);
					return daysElapsed.getDays() >= webPasswordExpirePromptFrequency;
				}
			} else {
				return false;
			}
		}
	}

	@Autowired
	public JdbcUserDetailsDaoImpl(DataSource ds, ConfigDao configDao) {
		this.operations = Database.getOperations(ds);
		this.configDao = configDao;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException, DataAccessException {
		if (username.trim().isEmpty()) {
			throw new UsernameNotFoundException(username);
		} else {
			QueryDefinition query = new QueryDefinition("Payee_");
			query.select("Payee_", "PayeeID_");
			query.select("Payee_", "Name_");
			query.select("Payee_", "Email_");
			query.select("WebPassword", "Password");
			query.select("WebPassword", "Salt");
			query.select("Users", "Created");
			query.select("WebPassword", "PasswordLastChanged");
			query.select("Users", "LastLogin");
			query.select("Users", "Locked");
			query.select("Users", "ChangePasswordOnNextLogin");
			query.select("Users", "LastPasswordExpirePrompt");
			Join usersJoin = new Join("Users", Join.Type.INNER);
			usersJoin.newConstraint("Payee_", "PayeeID_", Constraint.Operator.Equals, "Users", "PayeeID");
			query.joinWith(usersJoin);
			QueryDefinition pwdQd = JdbcUserDaoImpl.getCurrentPwQd();
			pwdQd.select("WebPassword", "PayeeID");
			pwdQd.select("WebPassword", "Password");
			pwdQd.select("WebPassword", "Salt");
			pwdQd.select("WebPassword", "PasswordLastChanged");
			Join pwJoin = new Join(pwdQd, "WebPassword", Join.Type.INNER);
			pwJoin.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, "WebPassword", "PayeeID");
			query.joinWith(pwJoin);
			String escapedUsername = StringEscapeUtils.escapeSql(username.toLowerCase());
			CustomConstraint constraint;
			if (VaricentContext.isModelUnicode()) {
				constraint = new CustomConstraint("LOWER([Payee_].[Email_]) = N'" + escapedUsername + "'");
			} else {
				constraint = new CustomConstraint("LOWER([Payee_].[Email_]) = '" + escapedUsername + "'");
			}

			query.addConstraint(constraint);
			QueryBuilder qb = Database.getQueryBuilder();
			List<UserAccount> users = this.operations.query(qb.toSql(query), this.userMapper);
			if (users.isEmpty()) {
				throw new UsernameNotFoundException(username);
			} else {
				return users.get(0);
			}
		}
	}
}
