package com.varicent.security.domain;

public class CSRFCommand {
	private String token;

	public boolean checkAndUpdateToken() {
		UserAccount user = UserAccount.getCurrent();
		if (user != null && user.isValidToken(this.getToken())) {
			return true;
		}

		this.updateToken();
		return false;
	}

	public void updateToken() {
		UserAccount user = UserAccount.getCurrent();
		this.setToken(user == null ? null : user.issueToken());
	}

	public String getToken() {
		return this.token;
	}

	public void setToken(String token) {
		this.token = token;
	}
}
