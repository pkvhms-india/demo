package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class DataDisplayStyle {
	private Borders borders = new Borders();
	private Padding padding = new Padding();

	public static DataDisplayStyle toDataDisplayStyle(Element root) throws JDOMException {
		DataDisplayStyle style = new DataDisplayStyle();
		setDataDisplayStyle(style, root);
		return style;
	}

	protected static void setDataDisplayStyle(DataDisplayStyle style, Element root) throws JDOMException {
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element borders = (Element) XPathWrapper.selectSingleNode(root, "v:Borders", ns);
		Element padding = (Element) XPathWrapper.selectSingleNode(root, "v:Padding", ns);
		style.setBorders(Borders.toBorders(borders));
		style.setPadding(Padding.toPadding(padding));
	}

	public Borders getBorders() {
		return this.borders;
	}

	public Padding getPadding() {
		return this.padding;
	}

	public void setBorders(Borders borders) {
		this.borders = borders;
	}

	public void setPadding(Padding padding) {
		this.padding = padding;
	}
}
