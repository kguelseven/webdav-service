package com.example.webdav.util;

import com.example.webdav.model.WebDavProperty;
import com.example.webdav.model.WebDavResource;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class WebDavXmlBuilder {

    private static final String DAV_NAMESPACE = "DAV:";
    private static final DateTimeFormatter RFC_1123_FORMATTER =
        DateTimeFormatter.RFC_1123_DATE_TIME;

    public static String buildMultiStatusResponse(List<WebDavResource> resources) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        xml.append("<D:multistatus xmlns:D=\"DAV:\">\n");

        for (WebDavResource resource : resources) {
            xml.append("  <D:response>\n");
            xml.append("    <D:href>").append(escapeXml(resource.getHref())).append("</D:href>\n");
            xml.append("    <D:propstat>\n");
            xml.append("      <D:prop>\n");

            for (WebDavProperty property : resource.getProperties()) {
                appendProperty(xml, property);
            }

            xml.append("      </D:prop>\n");
            xml.append("      <D:status>HTTP/1.1 200 OK</D:status>\n");
            xml.append("    </D:propstat>\n");
            xml.append("  </D:response>\n");
        }

        xml.append("</D:multistatus>");
        return xml.toString();
    }

    private static void appendProperty(StringBuilder xml, WebDavProperty property) {
        String name = property.getName();
        String value = property.getValue();

        if (value != null && !value.isEmpty()) {
            xml.append("        <D:").append(name).append(">")
               .append(escapeXml(value))
               .append("</D:").append(name).append(">\n");
        } else {
            xml.append("        <D:").append(name).append("/>\n");
        }
    }

    public static String buildErrorResponse(int statusCode, String message) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        xml.append("<D:error xmlns:D=\"DAV:\">\n");
        xml.append("  <D:message>").append(escapeXml(message)).append("</D:message>\n");
        xml.append("</D:error>");
        return xml.toString();
    }

    public static String buildLockDiscoveryResponse(String lockToken, String owner) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        xml.append("<D:prop xmlns:D=\"DAV:\">\n");
        xml.append("  <D:lockdiscovery>\n");
        xml.append("    <D:activelock>\n");
        xml.append("      <D:locktype><D:write/></D:locktype>\n");
        xml.append("      <D:lockscope><D:exclusive/></D:lockscope>\n");
        xml.append("      <D:depth>0</D:depth>\n");
        xml.append("      <D:owner>").append(escapeXml(owner)).append("</D:owner>\n");
        xml.append("      <D:timeout>Second-3600</D:timeout>\n");
        xml.append("      <D:locktoken>\n");
        xml.append("        <D:href>").append(escapeXml(lockToken)).append("</D:href>\n");
        xml.append("      </D:locktoken>\n");
        xml.append("    </D:activelock>\n");
        xml.append("  </D:lockdiscovery>\n");
        xml.append("</D:prop>");
        return xml.toString();
    }

    private static String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&apos;");
    }
}
