package com.gs;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.Map;

public class XmlUtils {

    public static void setAttributes(Document document, String tagName, Map<String, String> attributes) {
        NodeList nodeList = document.getElementsByTagName(tagName);

        if (nodeList.getLength() == 0) {
            throw new IllegalArgumentException("Tag not found: " + tagName);
        }

        Element element = (Element) nodeList.item(0);

        for (Map.Entry<String, String> entry : attributes.entrySet()) {
            element.setAttribute(entry.getKey(), entry.getValue());
        }
    }
}
