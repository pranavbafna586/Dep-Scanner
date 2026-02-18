package com.example.depanalyzer.service;

import com.example.depanalyzer.exception.AnalysisException;
import com.example.depanalyzer.model.Dependency;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MavenParserService {
    private static final Pattern PROPERTY_REF = Pattern.compile("\\$\\{([^}]+)}");

    public List<Dependency> parse(Path pomPath) {
        try {
            return parse(Files.readString(pomPath, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new AnalysisException("Failed to parse pom.xml: " + ex.getMessage(), ex);
        }
    }

    public List<Dependency> parse(byte[] pomBytes) {
        return parse(new String(pomBytes, StandardCharsets.UTF_8));
    }

    public List<Dependency> parse(String pomContent) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            Document document = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(pomContent.getBytes(StandardCharsets.UTF_8)));
            document.getDocumentElement().normalize();

            Map<String, String> properties = extractProperties(document);
            Map<String, Dependency> unique = new LinkedHashMap<>();

            NodeList dependencyNodes = document.getElementsByTagName("dependency");
            for (int i = 0; i < dependencyNodes.getLength(); i++) {
                Node node = dependencyNodes.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element depElement = (Element) node;
                String groupId = getDirectChildText(depElement, "groupId");
                String artifactId = getDirectChildText(depElement, "artifactId");
                String version = getDirectChildText(depElement, "version");

                if (groupId == null || artifactId == null) {
                    continue;
                }
                if (version == null || version.isBlank()) {
                    version = "UNKNOWN";
                }

                groupId = resolveProperties(groupId, properties);
                artifactId = resolveProperties(artifactId, properties);
                version = resolveProperties(version, properties);
                Dependency dependency = new Dependency(groupId.trim(), artifactId.trim(), version.trim());
                unique.put(groupId + ":" + artifactId + ":" + version, dependency);
            }

            return new ArrayList<>(unique.values());
        } catch (Exception ex) {
            throw new AnalysisException("Failed to parse pom.xml: " + ex.getMessage(), ex);
        }
    }

    private Map<String, String> extractProperties(Document document) {
        Map<String, String> properties = new LinkedHashMap<>();

        NodeList projectNodes = document.getElementsByTagName("project");
        if (projectNodes.getLength() > 0) {
            Element project = (Element) projectNodes.item(0);
            String projectVersion = getDirectChildText(project, "version");
            if (projectVersion != null) {
                properties.put("project.version", projectVersion.trim());
            }
        }

        NodeList propertyNodes = document.getElementsByTagName("properties");
        if (propertyNodes.getLength() > 0) {
            Node propertiesNode = propertyNodes.item(0);
            NodeList childNodes = propertiesNode.getChildNodes();
            for (int i = 0; i < childNodes.getLength(); i++) {
                Node node = childNodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    properties.put(node.getNodeName(), node.getTextContent().trim());
                }
            }
        }
        return properties;
    }

    private String resolveProperties(String value, Map<String, String> properties) {
        String current = value;
        for (int i = 0; i < 5; i++) {
            Matcher matcher = PROPERTY_REF.matcher(current);
            if (!matcher.find()) {
                return current;
            }
            String key = matcher.group(1);
            String replacement = properties.get(key);
            if (replacement == null) {
                return current;
            }
            current = matcher.replaceFirst(Matcher.quoteReplacement(replacement));
        }
        return current;
    }

    private String getDirectChildText(Element parent, String tagName) {
        NodeList childNodes = parent.getChildNodes();
        for (int i = 0; i < childNodes.getLength(); i++) {
            Node node = childNodes.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && tagName.equals(node.getNodeName())) {
                return node.getTextContent();
            }
        }
        return null;
    }
}
