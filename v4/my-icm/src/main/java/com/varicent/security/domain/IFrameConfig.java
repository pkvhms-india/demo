package com.varicent.security.domain;

public class IFrameConfig {
	private static boolean enabled;

	public static boolean iFrameEnabled() {
		return enabled;
	}

	public IFrameConfig(String allowIFrame) {
		try {
			enabled = Boolean.parseBoolean(allowIFrame);
		} catch (Exception var3) {
			enabled = true;
		}

	}
}
