package com.varicent.webform.dao;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.reporting.domain.LinkParam;
import com.varicent.webform.domain.Link;

public class LinkParser {
	private DocumentBuilderFactory docBuilderFactory;
	private DocumentBuilder docBuilder;
	private LinkTabVerifier linkTabVerifier;

	public LinkParser(LinkTabVerifier linkTabVerifier) {
		this.linkTabVerifier = linkTabVerifier;
	}

	public void Open() throws ParserConfigurationException {
		this.docBuilderFactory = DocumentBuilderFactory.newInstance();
		this.docBuilderFactory.setFeature("http://javax.xml.XMLConstants/feature/secure-processing", true);
		this.docBuilder = this.docBuilderFactory.newDocumentBuilder();
	}

	public List<Link> UnmarshalLinks(String linkXml) throws SAXException, IOException {
		List<Link> links = new ArrayList();
		InputSource is = new InputSource(new StringReader(linkXml));
		Document doc = this.docBuilder.parse(is);
		Node linkCollectionNode = doc.getFirstChild();
		NodeList linkNodes = linkCollectionNode.getChildNodes();
		int i = 0;

		for (int j = linkNodes.getLength(); i < j; ++i) {
			Node linkNode = linkNodes.item(i);
			NamedNodeMap attributes = linkNode.getAttributes();
			Node nilAttribute = attributes.getNamedItem("xsi:nil");
			Link link = null;
			boolean linkShouldBeNull = nilAttribute != null && Boolean.valueOf(nilAttribute.getNodeValue());
			if (!linkShouldBeNull) {
				link = this.ParseLink(linkNode);
			}

			links.add(link);
		}

		return links;
	}

	public Link UnmarshalLink(String linkXml) throws SAXException, IOException {
		InputSource is = new InputSource(new StringReader(linkXml));
		Document doc = this.docBuilder.parse(is);
		Node linkNode = doc.getFirstChild();
		Link link = this.ParseLink(linkNode);
		return link;
	}

	private Link ParseLink(Node linkNode) {
		NodeList linkChildren = linkNode.getChildNodes();
		String targetDocument = null;
		Collection<LinkParam> linkParams = null;
		String webTabID = null;
		String targetID = null;
		boolean isTargetReport = false;
		boolean isTargetWebForm = false;
		int i = 0;

		for (int j = linkChildren.getLength(); i < j; ++i) {
			Node node = linkChildren.item(i);
			String nodeName = node.getNodeName();
			if (nodeName.equals("Document")) {
				targetDocument = node.getTextContent();
			} else if (nodeName.equals("Parameters")) {
				linkParams = this.parseLinkParams(node);
			} else if (nodeName.equals("WebTabID")) {
				webTabID = node.getTextContent();
			} else if (nodeName.equals("TargetType")) {
				String targetType = node.getTextContent();
				if (targetType.equals("WebReport")) {
					isTargetReport = true;
				} else if (targetType.equals("WebForm")) {
					isTargetWebForm = true;
				}
			} else if (nodeName.equals("TargetID")) {
				targetID = node.getTextContent();
			}
		}

		if (webTabID != null && !webTabID.isEmpty() && (isTargetReport || isTargetWebForm)) {
			i = Integer.parseInt(targetID);
			boolean webTabApplies = false;
			if (isTargetReport) {
				webTabApplies = this.linkTabVerifier.isWebReportInTheTab(i, Integer.parseInt(webTabID));
			} else {
				webTabApplies = this.linkTabVerifier.isWebFormInTheTab(i, Integer.parseInt(webTabID));
			}

			if (webTabApplies) {
				linkParams.add(new LinkParam("tabId", "Constant", webTabID));
			}
		}

		return new Link(targetDocument, linkParams);
	}

	private Collection<LinkParam> parseLinkParams(Node parametersNode) {
		NodeList itemNodes = parametersNode.getChildNodes();
		int itemNodesCount = itemNodes.getLength();
		Collection<LinkParam> map = new ArrayList(itemNodesCount);

		for (int i = 0; i < itemNodesCount; ++i) {
			Node itemNode = itemNodes.item(i);
			Node keyNode = itemNode.getFirstChild();
			String key = keyNode.getFirstChild().getTextContent();
			Node valueNode = itemNode.getLastChild();
			LinkParam value = this.parseLinkParam(key, valueNode);
			map.add(value);
		}

		return map;
	}

	private LinkParam parseLinkParam(String paramName, Node valueNode) {
		Node linkParameterValueNode = valueNode.getFirstChild();
		Node source = linkParameterValueNode.getFirstChild();
		Node value = source.getNextSibling();
		String paramValue = value.getTextContent();
		Node type = value.getNextSibling();
		String paramType = type.getTextContent();
		return new LinkParam("L_" + paramName, paramType, paramValue);
	}
}
