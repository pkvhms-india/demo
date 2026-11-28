package com.varicent.reporting.domain.ui;

import java.awt.Color;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.common.ui.domain.CellFont;
import com.varicent.common.ui.domain.CellStyle;
import com.varicent.core.util.XPathWrapper;

public class ReportingCellStyle extends CellStyle {
	public static final String transparent = "#00FFFFFF";
	private float BWTop;
	private float BWLeft;
	private float BWBottom;
	private float BWRight;

	public static ReportingCellStyle defaultStyle() {
		return new ReportingCellStyle(CellFont.defaultFont(), Color.BLACK, Color.WHITE, CellStyle.Alignment.LEFT, 0.0F,
				0.0F, 0.0F, 0.0F);
	}

	public static ReportingCellStyle toCellStyle(Element root) throws JDOMException {
		return toCellStyle(root, (Borders) null);
	}

	public static ReportingCellStyle toCellStyle(Element root, Borders defaultBorders) throws JDOMException {
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element fontNode = (Element) XPathWrapper.selectSingleNode(root, "v:FontDefinition", ns);
		Element foreColorNode = (Element) XPathWrapper.selectSingleNode(root, "v:ForeColor/v:Color", ns);
		Element backColorNode = (Element) XPathWrapper.selectSingleNode(root, "v:BackColor/v:Color", ns);
		Element alignmentNode = (Element) XPathWrapper.selectSingleNode(root, "v:TextAlignment", ns);
		Element BWTop = (Element) XPathWrapper.selectSingleNode(root, "v:BorderWidthTop", ns);
		Element BWLeft = (Element) XPathWrapper.selectSingleNode(root, "v:BorderWidthLeft", ns);
		Element BWBottom = (Element) XPathWrapper.selectSingleNode(root, "v:BorderWidthBottom", ns);
		Element BWRight = (Element) XPathWrapper.selectSingleNode(root, "v:BorderWidthRight", ns);
		CellFont font = ReportingUIUtility.toCellFont(fontNode);
		Color color = toColor(foreColorNode);
		Color backColor = toColor(backColorNode);
		String alignmentString = alignmentNode.getText();
		CellStyle.Alignment alignment;
		if (alignmentString.equalsIgnoreCase("JUSTIFY")) {
			alignment = CellStyle.Alignment.JUSTIFY;
		} else if (alignmentString.equalsIgnoreCase("LEFT")) {
			alignment = CellStyle.Alignment.LEFT;
		} else if (alignmentString.equalsIgnoreCase("CENTER")) {
			alignment = CellStyle.Alignment.CENTER;
		} else if (alignmentString.equalsIgnoreCase("RIGHT")) {
			alignment = CellStyle.Alignment.RIGHT;
		} else {
			alignment = CellStyle.Alignment.LEFT;
		}

		float BWT = 0.0F;
		float BWL = 0.0F;
		float BWB = 0.0F;
		float BWR = 0.0F;
		if (BWTop != null) {
			BWT = Integer.parseInt(BWTop.getValue());
			BWL = Integer.parseInt(BWLeft.getValue());
			BWB = Integer.parseInt(BWBottom.getValue());
			BWR = Integer.parseInt(BWRight.getValue());
		} else if (defaultBorders != null) {
			BWT = defaultBorders.getTop().getWidth();
			BWL = defaultBorders.getLeft().getWidth();
			BWB = defaultBorders.getBottom().getWidth();
			BWR = defaultBorders.getRight().getWidth();
		}

		return new ReportingCellStyle(font, color, backColor, alignment, BWT, BWL, BWB, BWR);
	}

	public static Color toColor(Element root) {
		String rawColor = root.getText();
		Color color = Color.decode(rawColor);
		return rawColor.equals("#00FFFFFF") ? new Color(color.getRed(), color.getGreen(), color.getBlue(), 0) : color;
	}

	public ReportingCellStyle(CellFont font, Color color, Color backColor, CellStyle.Alignment alignment, float BWTop,
			float BWLeft, float BWBottom, float BWRight) {
		super(font, color, backColor, alignment);
		this.BWTop = BWTop;
		this.BWLeft = BWLeft;
		this.BWBottom = BWBottom;
		this.BWRight = BWRight;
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
	public CellFont getFont() {
		return this.font;
	}

	public float getBWTop() {
		return this.BWTop;
	}

	public float getBWLeft() {
		return this.BWLeft;
	}

	public float getBWBottom() {
		return this.BWBottom;
	}

	public float getBWRight() {
		return this.BWRight;
	}

	public void setBorders(ReportingCellStyle other) {
		this.BWTop = other.BWTop;
		this.BWLeft = other.BWLeft;
		this.BWBottom = other.BWBottom;
		this.BWRight = other.BWRight;
	}
}
