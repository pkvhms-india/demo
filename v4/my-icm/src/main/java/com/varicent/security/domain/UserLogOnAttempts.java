package com.varicent.security.domain;

public class UserLogOnAttempts {
	private static final long serialVersionUID = 1L;
	private final String payeeID;
	private final int logOnAttempts;
	private final boolean isLocked;

	public UserLogOnAttempts(String payeeID, int logOnAttempts, boolean isLocked) {
		this.payeeID = payeeID;
		this.logOnAttempts = logOnAttempts;
		this.isLocked = isLocked;
	}

	public String getPayeeID() {
		return this.payeeID;
	}

	public int getLogOnAttempts() {
		return this.logOnAttempts;
	}

	public boolean isLocked() {
		return this.isLocked;
	}
}
