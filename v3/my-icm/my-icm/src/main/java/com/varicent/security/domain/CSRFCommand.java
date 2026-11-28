package com.varicent.security.domain;

public class CSRFCommand {
	private String token;

	public boolean checkAndUpdateToken() {
		if (this.getToken() != null && this.getToken().equals(UserAccount.getCurrent().getToken())) {
			return true;
		} else {
			this.updateToken();
			return false;
		}
	}

	public void updateToken() {
		this.setToken(UserAccount.getCurrent().getToken());
	}

	public String getToken() {
		return this.token;
	}

	public void setToken(String token) {
		this.token = token;
	}
}
