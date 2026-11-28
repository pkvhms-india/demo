package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class Padding {
	private float top;
	private float bottom;
	private float left;
	private float right;

	public static Padding toPadding(Element root) throws JDOMException {
		Padding style = new Padding();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element top = (Element) XPathWrapper.selectSingleNode(root, "v:Top", ns);
		Element bottom = (Element) XPathWrapper.selectSingleNode(root, "v:Bottom", ns);
		Element left = (Element) XPathWrapper.selectSingleNode(root, "v:Left", ns);
		Element right = (Element) XPathWrapper.selectSingleNode(root, "v:Right", ns);
		style.setTop(Float.parseFloat(top.getText()));
		style.setBottom(Float.parseFloat(bottom.getText()));
		style.setLeft(Float.parseFloat(left.getText()));
		style.setRight(Float.parseFloat(right.getText()));
		return style;
	}

	public Padding() {
		this(2.0F, 2.0F, 2.0F, 2.0F);
	}

	public Padding(float top, float bottom, float left, float right) {
		this.top = top;
		this.bottom = bottom;
		this.left = left;
		this.right = right;
	}

	public float getBottom() {
		return this.bottom;
	}

	public float getLeft() {
		return this.left;
	}

	public float getRight() {
		return this.right;
	}

	public float getTop() {
		return this.top;
	}

	public void setBottom(float bottom) {
		this.bottom = bottom;
	}

	public void setLeft(float left) {
		this.left = left;
	}

	public void setRight(float right) {
		this.right = right;
	}

	public void setTop(float top) {
		this.top = top;
	}

	public void ScaleToSize(float scale) {
		assert scale > 0.0F;

		this.top *= scale;
		this.left *= scale;
		this.right *= scale;
		this.bottom *= scale;
	}
}
