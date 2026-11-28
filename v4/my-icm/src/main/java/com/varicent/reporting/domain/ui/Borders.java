package com.varicent.reporting.domain.ui;

import java.awt.Color;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class Borders {
	private Border top;
	private Border bottom;
	private Border left;
	private Border right;

	public static Borders toBorders(Element root) throws JDOMException {
		Borders borders = new Borders();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element top = (Element) XPathWrapper.selectSingleNode(root, "v:Top/v:Border", ns);
		Element bottom = (Element) XPathWrapper.selectSingleNode(root, "v:Bottom/v:Border", ns);
		Element left = (Element) XPathWrapper.selectSingleNode(root, "v:Left/v:Border", ns);
		Element right = (Element) XPathWrapper.selectSingleNode(root, "v:Right/v:Border", ns);
		borders.setTop(Border.toBorder(top));
		borders.setBottom(Border.toBorder(bottom));
		borders.setLeft(Border.toBorder(left));
		borders.setRight(Border.toBorder(right));
		return borders;
	}

	public Borders() {
		this.top = new Border();
		this.bottom = new Border();
		this.left = new Border();
		this.right = new Border();
	}

	public Borders(Border top, Border bottom, Border left, Border right) {
		this.top = top;
		this.bottom = bottom;
		this.left = left;
		this.right = right;
	}

	public Border getBottom() {
		return this.bottom;
	}

	public Border getLeft() {
		return this.left;
	}

	public Border getRight() {
		return this.right;
	}

	public Border getTop() {
		return this.top;
	}

	public void setBottom(Border bottom) {
		this.bottom = bottom;
	}

	public void setColor(Color color) {
		this.top.setColor(color);
		this.bottom.setColor(color);
		this.left.setColor(color);
		this.right.setColor(color);
	}

	public void setLeft(Border left) {
		this.left = left;
	}

	public void setRight(Border right) {
		this.right = right;
	}

	public void setTop(Border top) {
		this.top = top;
	}

	public void setWidth(float width) {
		this.top.setWidth(width);
		this.bottom.setWidth(width);
		this.left.setWidth(width);
		this.right.setWidth(width);
	}

	public void ScaleToSize(float scale) {
		assert scale > 0.0F;

		this.top.setWidth(this.top.getWidth() * scale);
		this.left.setWidth(this.left.getWidth() * scale);
		this.right.setWidth(this.right.getWidth() * scale);
		this.bottom.setWidth(this.bottom.getWidth() * scale);
	}
}
