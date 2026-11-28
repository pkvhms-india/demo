package com.varicent.webform.domain.ui;

import java.awt.Color;

import com.varicent.common.ui.domain.CellStyle;

public class WebFormCellStyle extends CellStyle {
	private final int id;

	public static WebFormCellStyle defaultStyle() {
		return new WebFormCellStyle(0, com.varicent.common.ui.domain.CellFont.defaultFont(), Color.BLACK, Color.WHITE,
				CellStyle.Alignment.LEFT);
	}

	public WebFormCellStyle(int id, com.varicent.common.ui.domain.CellFont font, Color color, Color backColor,
			CellStyle.Alignment alignment) {
		super(font, color, backColor, alignment);
		this.id = id;
	}

	@Override
	public CellStyle.Alignment getAlignment() {
		return this.alignment;
	}

	@Override
	public Color getBackColor() {
		return this.backColor;
	}

	@Override
	public Color getColor() {
		return this.color;
	}

	@Override
	public com.varicent.common.ui.domain.CellFont getFont() {
		return this.font;
	}

	public int getId() {
		return this.id;
	}
}
