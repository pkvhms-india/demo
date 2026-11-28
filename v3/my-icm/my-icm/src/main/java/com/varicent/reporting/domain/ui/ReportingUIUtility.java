package com.varicent.reporting.domain.ui;

import java.util.List;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.common.ui.domain.CellFont;
import com.varicent.core.util.XPathWrapper;

public class ReportingUIUtility {
	public static CellFont toCellFont(Element root) throws JDOMException {
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element familyNode = (Element) XPathWrapper.selectSingleNode(root, "v:Family", ns);
		Element sizeNode = (Element) XPathWrapper.selectSingleNode(root, "v:Size", ns);
		Element weightNode = (Element) XPathWrapper.selectSingleNode(root, "v:Weight", ns);
		Element styleNode = (Element) XPathWrapper.selectSingleNode(root, "v:Style", ns);
		List<?> textDecorations = XPathWrapper.selectNodes(root, "v:TextDecoration", ns);
		StringBuilder sb = new StringBuilder();

		for (Object textDecoration2 : textDecorations) {
			Element textDecoration = (Element) textDecoration2;
			if (sb.length() > 0) {
				sb.append(" ");
			}

			sb.append(textDecoration.getText().toLowerCase());
		}

		String family = familyNode.getText();
		float size = Float.parseFloat(sizeNode.getText());
		String weight = weightNode.getText();
		String style = styleNode.getText();
		return new CellFont(family, size, weight, style, sb.toString());
	}
}
