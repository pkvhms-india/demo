package com.varicent.reporting.domain;

public class WebReportPdfOptions {
	private final float AutoScaleValue = 0.7F;
	private boolean portraitOrientation;
	private boolean autoScale;
	private float customScalePercentage;
	private boolean includePageNumbers;
	private boolean TotalPageNumber;
	String footerText;

	public WebReportPdfOptions(boolean portraitOrientation, boolean autoScale, float customScalePercentage,
			boolean includePageNumbers, boolean TotalPageNumber, String footerText) {
		this.portraitOrientation = portraitOrientation;
		this.autoScale = autoScale;
		this.customScalePercentage = customScalePercentage;
		this.includePageNumbers = includePageNumbers;
		this.TotalPageNumber = TotalPageNumber;
		this.footerText = footerText;
	}

	public boolean isPortraitOrientation() {
		return this.portraitOrientation;
	}

	public void setPortraitOrientation(boolean portraitOrientation) {
		this.portraitOrientation = portraitOrientation;
	}

	public boolean isAutoScale() {
		return this.autoScale;
	}

	public void setAutoScale(boolean autoScale) {
		this.autoScale = autoScale;
	}

	public float getCustomScalePercentage() {
		return this.customScalePercentage;
	}

	public void setCustomScalePercentage(float customScalePercentage) {
		this.customScalePercentage = customScalePercentage;
	}

	public boolean isIncludePageNumbers() {
		return this.includePageNumbers;
	}

	public void setIncludePageNumbers(boolean includePageNumbers) {
		this.includePageNumbers = includePageNumbers;
	}

	public boolean isTotalPageNumber() {
		return this.TotalPageNumber;
	}

	public void setTotalPageNumber(boolean TotalPageNumber) {
		this.TotalPageNumber = TotalPageNumber;
	}

	public String getFooterText() {
		return this.footerText;
	}

	public void setIncludePageNumbers(String footerText) {
		this.footerText = footerText;
	}

	public float getCalculatedScaleValue() {
		return this.isAutoScale() ? 0.7F : this.customScalePercentage / 100.0F;
	}

	public static float getCalculatedScaleValue(float width, float height, float maxWidth, float maxHeight) {
		float hScale = 1.0F;
		float wScale = 1.0F;
		if (height > maxHeight) {
			hScale = maxHeight / height;
		}

		if (width > maxWidth) {
			wScale = maxWidth / width;
		}

		return Math.min(hScale, wScale);
	}
}
