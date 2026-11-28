package com.varicent.reporting.domain;

import javax.xml.namespace.NamespaceContext;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

public class XMLStreamWriterDecorator implements XMLStreamWriter {
	XMLStreamWriter writer;

	public XMLStreamWriterDecorator(XMLStreamWriter xmlWriter) {
		this.writer = xmlWriter;
	}

	@Override
	public void close() throws XMLStreamException {
		this.writer.close();
	}

	@Override
	public void flush() throws XMLStreamException {
		this.writer.flush();
	}

	@Override
	public NamespaceContext getNamespaceContext() {
		return this.writer.getNamespaceContext();
	}

	@Override
	public String getPrefix(String arg0) throws XMLStreamException {
		return this.writer.getPrefix(arg0);
	}

	@Override
	public Object getProperty(String arg0) throws IllegalArgumentException {
		return this.writer.getProperty(arg0);
	}

	@Override
	public void setDefaultNamespace(String arg0) throws XMLStreamException {
		this.writer.setDefaultNamespace(arg0);
	}

	@Override
	public void setNamespaceContext(NamespaceContext arg0) throws XMLStreamException {
		this.writer.setNamespaceContext(arg0);
	}

	@Override
	public void setPrefix(String arg0, String arg1) throws XMLStreamException {
		this.writer.setPrefix(arg0, arg1);
	}

	@Override
	public void writeAttribute(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeAttribute(arg0, arg1);
	}

	@Override
	public void writeAttribute(String arg0, String arg1, String arg2) throws XMLStreamException {
		this.writer.writeAttribute(arg0, arg1, arg2);
	}

	@Override
	public void writeAttribute(String arg0, String arg1, String arg2, String arg3) throws XMLStreamException {
		this.writer.writeAttribute(arg0, arg1, arg2, arg3);
	}

	@Override
	public void writeCData(String arg0) throws XMLStreamException {
		this.writer.writeCData(arg0);
	}

	@Override
	public void writeCharacters(String arg0) throws XMLStreamException {
		this.writer.writeCharacters(XMLStreamUtility.removeInvalidXMLCharacters(arg0));
	}

	@Override
	public void writeCharacters(char[] arg0, int arg1, int arg2) throws XMLStreamException {
		this.writer.writeCharacters(XMLStreamUtility.removeInvalidXMLCharacters(arg0), arg1, arg2);
	}

	@Override
	public void writeComment(String arg0) throws XMLStreamException {
		this.writer.writeComment(arg0);
	}

	@Override
	public void writeDTD(String arg0) throws XMLStreamException {
		this.writer.writeDTD(arg0);
	}

	@Override
	public void writeDefaultNamespace(String arg0) throws XMLStreamException {
		this.writer.writeDefaultNamespace(arg0);
	}

	@Override
	public void writeEmptyElement(String arg0) throws XMLStreamException {
		this.writer.writeEmptyElement(arg0);
	}

	@Override
	public void writeEmptyElement(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeEmptyElement(arg0);
	}

	@Override
	public void writeEmptyElement(String arg0, String arg1, String arg2) throws XMLStreamException {
		this.writer.writeEmptyElement(arg0, arg1, arg2);
	}

	@Override
	public void writeEndDocument() throws XMLStreamException {
		this.writer.writeEndDocument();
	}

	@Override
	public void writeEndElement() throws XMLStreamException {
		this.writer.writeEndElement();
	}

	@Override
	public void writeEntityRef(String arg0) throws XMLStreamException {
		this.writer.writeEntityRef(arg0);
	}

	@Override
	public void writeNamespace(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeNamespace(arg0, arg1);
	}

	@Override
	public void writeProcessingInstruction(String arg0) throws XMLStreamException {
		this.writer.writeProcessingInstruction(arg0);
	}

	@Override
	public void writeProcessingInstruction(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeProcessingInstruction(arg0, arg1);
	}

	@Override
	public void writeStartDocument() throws XMLStreamException {
		this.writer.writeStartDocument();
	}

	@Override
	public void writeStartDocument(String arg0) throws XMLStreamException {
		this.writer.writeStartDocument(arg0);
	}

	@Override
	public void writeStartDocument(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeStartDocument(arg0, arg1);
	}

	@Override
	public void writeStartElement(String arg0) throws XMLStreamException {
		this.writer.writeStartElement(arg0);
	}

	@Override
	public void writeStartElement(String arg0, String arg1) throws XMLStreamException {
		this.writer.writeStartElement(arg0, arg1);
	}

	@Override
	public void writeStartElement(String arg0, String arg1, String arg2) throws XMLStreamException {
		this.writer.writeStartElement(arg0, arg1, arg2);
	}
}
