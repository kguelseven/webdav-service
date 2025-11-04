package com.example.webdav.model;

import java.util.ArrayList;
import java.util.List;

public class WebDavResource {
    private String href;
    private List<WebDavProperty> properties;

    public WebDavResource(String href) {
        this.href = href;
        this.properties = new ArrayList<>();
    }

    public String getHref() {
        return href;
    }

    public void setHref(String href) {
        this.href = href;
    }

    public List<WebDavProperty> getProperties() {
        return properties;
    }

    public void addProperty(WebDavProperty property) {
        this.properties.add(property);
    }

    public void addProperty(String name, String value) {
        this.properties.add(new WebDavProperty(name, value));
    }
}
