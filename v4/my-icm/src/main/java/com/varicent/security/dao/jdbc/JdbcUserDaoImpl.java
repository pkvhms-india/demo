package com.varicent.security.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

import org.apache.commons.lang.StringEscapeUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.security.authentication.encoding.PasswordEncoder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Repository;

import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.config.dao.ConfigDao;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.CustomConstraint;
import com.varicent.common.query.domain.DeleteDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.sql.delete.DeleteBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.security.dao.UserDao;
import com.varicent.security.domain.UserAccount;
import com.varicent.security.domain.UserLogOnAttempts;

@Repository("userDao")
public class JdbcUserDaoImpl implements UserDao {
	private final JdbcOperations operations;
	private final AuditDao auditDao;
	private final ConfigDao configDao;
	private final RowMapper<UserLogOnAttempts> userLogOnAttemptsMapper = new RowMapper<UserLogOnAttempts>() {
		@Override
		public UserLogOnAttempts mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new UserLogOnAttempts(rs.getString("PayeeID"), rs.getInt("FailedLogOnAttempts"),
					rs.getInt("Locked") != 0);
		}
	};

	@Autowired
	public JdbcUserDaoImpl(DataSource ds, AuditDao auditDao, ConfigDao configDao) {
		this.operations = Database.getOperations(ds);
		this.auditDao = auditDao;
		this.configDao = configDao;
	}

	@Override
	public boolean isWebEnabled(String payeeID) {
		QueryDefinition query = new QueryDefinition("Users");
		query.selectCount();
		query.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
		QueryBuilder qb = Database.getQueryBuilder();
		int count = (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
		return count == 1;
	}

	@Override
	public boolean isValidResetKey(String key) {
		QueryDefinition query = new QueryDefinition("WebPasswordReset");
		query.selectCount();
		Join join = new Join("Users", Join.Type.INNER);
		join.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, "WebPasswordReset", "PayeeID");
		query.joinWith(join);
		query.newConstraint("WebPasswordReset", "Key", Constraint.Operator.Equals, key);
		this.addCustomTimeConstraint(query);
		QueryBuilder qb = Database.getQueryBuilder();
		int count = (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
		return count == 1;
	}

	@Override
	public boolean isPasswordInHistory(String payeeId, String password, PasswordEncoder encoder) {
		int maxPasswordHistory = this.configDao.getIntValue(ConfigDao.Key.WEB_PASSWORD_HISTORY);
		if (maxPasswordHistory > 0) {
			QueryDefinition query = getHistoryPwQd();
			query.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeId);
			query.orderBy("WebPassword", "ID", true);
			query.limitTo(maxPasswordHistory);
			query.select("WebPassword", "Password");
			query.select("WebPassword", "Salt");
			QueryBuilder qb = Database.getQueryBuilder();
			SqlRowSet result = this.operations.queryForRowSet(qb.toSql(query));

			while (result.next()) {
				String pass = result.getString("Password");
				String salt = result.getString("Salt");
				if (encoder.isPasswordValid(pass, password, salt)) {
					return true;
				}
			}
		}

		return false;
	}

	@Override
	public void changePassword(UserAccount user, String password, String salt) {
		this.changePassword(user.getPayeeId(), password, salt);
	}

	void changePassword(String payeeID, String password, String salt) {
		UpdateDefinition update = new UpdateDefinition("Users");
		update.set("ChangePasswordOnNextLogin", 0);
		update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
		this.insertPassword(payeeID, password, salt);
	}

	void insertPassword(String payeeID, String password, String salt) {
		InsertDefinition insert = new InsertDefinition("WebPassword",
				new String[] { "PayeeID", "Password", "Salt", "EncryptionVersion", "PasswordLastChanged" });
		insert.addValue(payeeID);
		insert.addValue(password);
		insert.addValue(salt);
		insert.addValue(3);
		insert.addSystemDateTime();
		InsertBuilder ib = Database.getInsertBuilder();
		this.operations.update(ib.toSql(insert));
	}

	void updatePassword(String payeeID, String password, String salt) {
		QueryDefinition qd = new QueryDefinition("WebPassword");
		qd.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeID);
		qd.selectMax("WebPassword", "ID", "max");
		int curId = (Integer) this.operations.queryForObject(qd.toSql(), Integer.class);
		UpdateDefinition ud = new UpdateDefinition("WebPassword");
		ud.newConstraint("WebPassword", "ID", Constraint.Operator.Equals, curId);
		ud.set("Password", password);
		ud.set("Salt", salt);
		ud.setSystemDateTime("PasswordLastChanged");
		ud.set("EncryptionVersion", 3);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(ud));
	}

	@Override
	public int getEncryptionVersion(String payeeID) {
		QueryDefinition query = getCurrentPwQd();
		query.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeID);
		query.select("WebPassword", "EncryptionVersion");
		QueryBuilder qb = Database.getQueryBuilder();
		return (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
	}

	@Override
	public String getPassword(String payeeID) {
		QueryDefinition query = getCurrentPwQd();
		query.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeID);
		query.select("WebPassword", "Password");
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> passwordList = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		return !passwordList.isEmpty() ? (String) passwordList.get(0) : null;
	}

	@Override
	public String getSalt(String payeeID) {
		QueryDefinition query = getCurrentPwQd();
		query.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, payeeID);
		query.select("WebPassword", "Salt");
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> saltList = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		return !saltList.isEmpty() ? (String) saltList.get(0) : null;
	}

	public static QueryDefinition getCurrentPwQd() {
		return getPwQd(true);
	}

	static QueryDefinition getHistoryPwQd() {
		return getPwQd(false);
	}

	static QueryDefinition getPwQd(boolean current) {
		QueryDefinition idQd = new QueryDefinition("WebPassword");
		idQd.selectMax("WebPassword", "ID", "ID");
		idQd.groupBy("WebPassword", "PayeeID");
		QueryDefinition idPayeeQd = new QueryDefinition("WebPassword");
		idPayeeQd.select("WebPassword", "PayeeID");
		idPayeeQd.select("WebPassword", "ID");
		idPayeeQd.addConstraint(
				new CustomConstraint("[WebPassword].[ID] " + (current ? "IN" : "NOT IN") + " (" + idQd.toSql() + ")"));
		String alias = "pwJoin";
		Join join = new Join(idPayeeQd, "pwJoin", Join.Type.INNER);
		join.newConstraint("WebPassword", "PayeeID", Constraint.Operator.Equals, "pwJoin", "PayeeID");
		QueryDefinition pwQd = new QueryDefinition("WebPassword");
		pwQd.joinWith(join);
		pwQd.newConstraint("WebPassword", "ID", Constraint.Operator.Equals, "pwJoin", "ID");
		return pwQd;
	}

	private static CustomConstraint getEmailConstraint(String username) {
		String escapedUsername = StringEscapeUtils.escapeSql(username.toLowerCase());
		CustomConstraint constraint = new CustomConstraint("LOWER([Payee_].[Email_]) = '" + escapedUsername + "'");
		return constraint;
	}

	private void addCustomTimeConstraint(QueryDefinition query) {
		int seconds = this.configDao.getIntValue(ConfigDao.Key.WEB_PASSWORD_RESET_EXPIRE_SECONDS);
		String sqlServerConstraint = "DATEDIFF(s, [WebPasswordReset].[Created], GETDATE()) < " + seconds;
		CustomConstraint timeConstraint = new CustomConstraint(sqlServerConstraint);
		query.addConstraint(timeConstraint);
	}

	@Override
	public String requestPasswordResetKey(String username) {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition query = new QueryDefinition("Users");
		query.select("Users", "PayeeID");
		Join payeeJoin = new Join("Payee_", Join.Type.INNER);
		payeeJoin.newConstraint("Payee_", "PayeeID_", Constraint.Operator.Equals, "Users", "PayeeID");
		query.joinWith(payeeJoin);
		query.addConstraint(getEmailConstraint(username));
		List<String> payeeIdList = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		if (!payeeIdList.isEmpty()) {
			String payeeID = payeeIdList.get(0);
			query = new QueryDefinition("WebPasswordReset");
			query.select("WebPasswordReset", "Key");
			query.newConstraint("WebPasswordReset", "PayeeID", Constraint.Operator.Equals, payeeID);
			List<String> keyList = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
			if (keyList.isEmpty()) {
				String newKey = getNewKey();
				this.addNewResetKey(newKey, payeeID);
				return newKey;
			}

			query = new QueryDefinition("WebPasswordReset");
			query.selectCount();
			query.newConstraint("WebPasswordReset", "Key", Constraint.Operator.Equals, keyList.get(0));
			this.addCustomTimeConstraint(query);
			int validCount = (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
			if (validCount != 1) {
				String newKey = getNewKey();
				this.updateResetKey(newKey, payeeID);
				return newKey;
			}
		}

		return null;
	}

	private void addNewResetKey(String key, String payeeId) {
		InsertDefinition insert = new InsertDefinition("WebPasswordReset",
				new String[] { "PayeeID", "Key", "Created" });
		insert.addValue(payeeId);
		insert.addValue(key);
		insert.addSystemDateTime();
		InsertBuilder ib = Database.getInsertBuilder();
		this.operations.update(ib.toSql(insert));
	}

	private void updateResetKey(String key, String payeeId) {
		UpdateDefinition update = new UpdateDefinition("WebPasswordReset");
		update.set("Key", key);
		update.setSystemDateTime("Created");
		update.newConstraint("WebPasswordReset", "PayeeID", Constraint.Operator.Equals, payeeId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	private static String getNewKey() {
		return UUID.randomUUID().toString();
	}

	@Override
	public String getPayeeIDFromResetPasswordKey(String key) {
		QueryDefinition query = new QueryDefinition("WebPasswordReset");
		query.select("WebPasswordReset", "PayeeID");
		query.newConstraint("WebPasswordReset", "Key", Constraint.Operator.Equals, key);
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> result = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		String payeeID = "";
		if (!result.isEmpty()) {
			payeeID = result.get(0);
		}

		return payeeID;
	}

	@Override
	public void resetPassword(String key, String newPassword, String salt) {
		String payeeID = this.getPayeeIDFromResetPasswordKey(key);
		if (!payeeID.isEmpty()) {
			QueryDefinition query = new QueryDefinition("Users");
			QueryBuilder qb = Database.getQueryBuilder();
			query.selectCount();
			query.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
			query.newConstraint("Users", "Locked", Constraint.Operator.Equals, 0);
			boolean wasLocked = this.operations.queryForObject(qb.toSql(query), Integer.class) == 0;
			UpdateDefinition update = new UpdateDefinition("Users");
			if (wasLocked) {
				update.set("Locked", 0);
			}

			update.set("FailedLogOnAttempts", 0);
			update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
			UpdateBuilder ub = Database.getUpdateBuilder();
			this.operations.update(ub.toSql(update));
			this.changePassword(payeeID, newPassword, salt);
			DeleteDefinition deleteDef = new DeleteDefinition("WebPasswordReset");
			deleteDef.newConstraint("WebPasswordReset", "PayeeID", Constraint.Operator.Equals, payeeID);
			DeleteBuilder db = Database.getDeleteBuilder();
			this.operations.update(db.toSql(deleteDef));
			if (wasLocked) {
				this.auditDao.log(new Message(Messages.Key.MODULE_WEB, new Object[0]),
						new Message(Messages.Key.EVENT_USER_UNLOCKED, new Object[0]),
						new Message(Messages.Key.EVENT_USER_UNLOCKED_MESSAGE, new Object[] { payeeID }), payeeID);
			}
		}

	}

	private void updateUser(String payeeID, int failures, boolean lock) {
		UpdateDefinition update = new UpdateDefinition("Users");
		update.set("FailedLogOnAttempts", failures);
		if (lock) {
			update.set("Locked", 1);
		}

		update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public void reportPasswordExpirePromptShown(UserAccount user) {
		UpdateDefinition update = new UpdateDefinition("Users");
		update.setSystemDateTime("LastPasswordExpirePrompt");
		update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public boolean reportLoginFailure(String username) {
		QueryDefinition query = new QueryDefinition("Users");
		query.select("Users", "PayeeID");
		query.select("Users", "FailedLogOnAttempts");
		query.select("Users", "Locked");
		Join join = new Join("Payee_", Join.Type.INNER);
		join.newConstraint("Payee_", "PayeeID_", Constraint.Operator.Equals, "Users", "PayeeID");
		query.joinWith(join);
		query.addConstraint(getEmailConstraint(username));
		QueryBuilder qb = Database.getQueryBuilder();
		List<UserLogOnAttempts> users = this.operations.query(qb.toSql(query), this.userLogOnAttemptsMapper);
		if (!users.isEmpty()) {
			String payeeID = users.get(0).getPayeeID();
			if (!users.get(0).isLocked()) {
				int currentFailures = users.get(0).getLogOnAttempts() + 1;
				int maxFailures = this.configDao.getIntValue(ConfigDao.Key.FAILED_WEB_LOG_ON_ATTEMPTS);
				boolean causesLock = currentFailures >= maxFailures;
				this.updateUser(payeeID, currentFailures, causesLock);
				if (causesLock) {
					this.auditDao.log(new Message(Messages.Key.MODULE_WEB, new Object[0]),
							new Message(Messages.Key.EVENT_USER_LOCKED, new Object[0]),
							new Message(Messages.Key.EVENT_USER_LOCKED_MESSAGE, new Object[] { payeeID }), payeeID);
				}

				return causesLock;
			}
		}

		return false;
	}

	@Override
	public void reportLoginSuccess(UserAccount user) {
		String payeeID = user.getPayeeId();
		UpdateDefinition update = new UpdateDefinition("Users");
		update.set("FailedLogOnAttempts", 0);
		update.setSystemDateTime("LastLogin");
		update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, payeeID);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
		this.LogUserLoginAuditEvent(user);
	}

	@Override
	public UserAccount loginUser(UserAccount user) {
		return this.loginUser(user, true);
	}

	@Override
	public UserAccount loginUser(UserAccount user, boolean updateAudit) {
		QueryDefinition query = new QueryDefinition("Users");
		query.select("Users", "LastLogin");
		query.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<?> results = this.operations.query(qb.toSql(query), RowMapperUtil.getDateMapper());
		Date lastLogin = null;
		if (results.size() != 0) {
			lastLogin = (Date) results.get(0);
		}

		UpdateDefinition update = new UpdateDefinition("Users");
		update.setSystemDateTime("LastLogin");
		update.newConstraint("Users", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
		Collection<GrantedAuthority> authorities = user.getAuthorities();
		UserAccount newUser = new UserAccount(user.getUsername(), user.getPassword(), user.getSalt(), user.getPayee(),
				lastLogin, user.isAccountNonLocked(), user.getLastPassChange(), new ArrayList(authorities));
		if (updateAudit) {
			this.LogUserLoginAuditEvent(newUser);
		}

		return newUser;
	}

	private void LogUserLoginAuditEvent(UserAccount user) {
		if (this.configDao.getBooleanValue(ConfigDao.Key.WEB_USER_LOGGING)) {
			Messages.Key msgKey = this.configDao.getBooleanValue(ConfigDao.Key.WEB_ENABLED)
					? Messages.Key.EVENT_LOGIN_MESSAGE
					: Messages.Key.EVENT_LOGIN_WEBDISABLED;
			this.auditDao.log(new Message(Messages.Key.MODULE_WEB, new Object[0]),
					new Message(Messages.Key.EVENT_LOGIN, new Object[0]),
					new Message(msgKey, new Object[] { user.getUsername() }), user);
		}

	}
}
