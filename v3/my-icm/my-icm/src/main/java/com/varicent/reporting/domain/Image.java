package com.varicent.reporting.domain;

public class Image {
	private static final String IMAGE_URL = "showImage.do?reportId=%s&imageId=%s";
	private static final String MIME_PREFIX = "image/";
	private final int reportId;
	private final int imageId;
	private final byte[] bytes;
	private final String type;

	public static Image empty() {
		return new Image(-1, -1, new byte[0], "image/jpeg");
	}

	public static String GetImageUrl(int reportId, int imageId) {
		return String.format("showImage.do?reportId=%s&imageId=%s", reportId, imageId);
	}

	public Image(int reportId, int imageId, byte[] bytes, String type) {
		this.reportId = reportId;
		this.imageId = imageId;
		this.bytes = bytes;
		this.type = type;
	}

	public byte[] getBytes() {
		return this.bytes;
	}

	public int getImageId() {
		return this.imageId;
	}

	public String getMimeType() {
		return "image/" + this.type;
	}

	public int getReportId() {
		return this.reportId;
	}

	public String getType() {
		return this.type;
	}
}
