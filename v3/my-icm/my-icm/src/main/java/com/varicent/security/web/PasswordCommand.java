package com.varicent.security.web;

import com.varicent.security.domain.CSRFCommand;

public class PasswordCommand extends CSRFCommand {
	private String oldPassword;
	private String newPassword;
	private String confirmPassword;

	public String getConfirmPassword() {
		return this.confirmPassword;
	}

	public String getNewPassword() {
		return this.newPassword;
	}

	public String getOldPassword() {
		return this.oldPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}

	public void setOldPassword(String oldPassword) {
		this.oldPassword = oldPassword;
	}
}
