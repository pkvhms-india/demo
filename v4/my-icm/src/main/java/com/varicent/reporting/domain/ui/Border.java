package com.varicent.reporting.domain.ui;

import java.awt.Color;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class Border {
	private Color color;
	private float width;

	public static Border toBorder(Element root) throws JDOMException {
		Border border = new Border();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element color = (Element) XPathWrapper.selectSingleNode(root, "v:Color", ns);
		Element width = (Element) XPathWrapper.selectSingleNode(root, "v:Width", ns);
		border.setColor(ReportingCellStyle.toColor(color));
		border.setWidth(Float.parseFloat(width.getText()));
		return border;
	}

	public Border() {
		this.color = Color.black;
		this.width = 0.0F;
	}

	public Border(Color color, float width) {
		this.color = color;
		this.width = width;
	}

	public Color getColor() {
		return this.color;
	}

	public float getWidth() {
		return this.width;
	}

	public void setColor(Color color) {
		this.color = color;
	}

	public void setWidth(float width) {
		this.width = width;
	}
}
