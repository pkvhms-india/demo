package com.varicent.security.web;

public class PasswordResetCommand {
	private String newPassword;
	private String confirmPassword;

	public String getConfirmPassword() {
		return this.confirmPassword;
	}

	public String getNewPassword() {
		return this.newPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}
}
