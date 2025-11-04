package com.example.webdav.service;

import com.example.webdav.model.WebDavResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class MockStorageService {

    private static final Logger logger = LoggerFactory.getLogger(MockStorageService.class);
    private final Map<String, MockResource> mockStorage = new HashMap<>();
    private final Map<String, String> locks = new HashMap<>();

    public MockStorageService() {
        // Initialize with a root collection
        mockStorage.put("/", new MockResource("/", true, 0, ZonedDateTime.now()));
    }

    public WebDavResource getResource(String path, int depth) {
        logger.info("PROPFIND: Retrieving properties for path '{}' with depth {}", path, depth);

        MockResource resource = mockStorage.get(path);
        if (resource == null) {
            logger.info("Resource '{}' not found, creating mock entry", path);
            resource = new MockResource(path, false, 0, ZonedDateTime.now());
        }

        WebDavResource webDavResource = new WebDavResource(path);
        webDavResource.addProperty("displayname", getDisplayName(path));
        webDavResource.addProperty("getcontentlength", String.valueOf(resource.size));
        webDavResource.addProperty("getlastmodified",
            resource.lastModified.format(DateTimeFormatter.RFC_1123_DATE_TIME));
        webDavResource.addProperty("creationdate",
            resource.lastModified.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        webDavResource.addProperty("resourcetype", resource.isCollection ? "<D:collection/>" : "");

        return webDavResource;
    }

    public List<WebDavResource> getResourceWithChildren(String path) {
        logger.info("PROPFIND: Retrieving properties for path '{}' and its children", path);

        List<WebDavResource> resources = new ArrayList<>();
        resources.add(getResource(path, 0));

        // Add mock children
        mockStorage.keySet().stream()
            .filter(key -> isDirectChild(path, key))
            .forEach(childPath -> resources.add(getResource(childPath, 0)));

        return resources;
    }

    public void createCollection(String path) {
        logger.info("MKCOL: Creating collection at path '{}'", path);
        mockStorage.put(path, new MockResource(path, true, 0, ZonedDateTime.now()));
    }

    public void createOrUpdateResource(String path, byte[] content) {
        logger.info("PUT: Creating/updating resource at path '{}' with {} bytes", path, content.length);
        mockStorage.put(path, new MockResource(path, false, content.length, ZonedDateTime.now()));
    }

    public byte[] getResourceContent(String path) {
        logger.info("GET: Retrieving content for path '{}'", path);
        MockResource resource = mockStorage.get(path);
        if (resource != null) {
            return ("Mock content for: " + path).getBytes();
        }
        return null;
    }

    public void deleteResource(String path) {
        logger.info("DELETE: Deleting resource at path '{}'", path);
        mockStorage.remove(path);
        // Remove children if it's a collection
        mockStorage.keySet().removeIf(key -> key.startsWith(path + "/"));
    }

    public void copyResource(String sourcePath, String destinationPath, boolean overwrite) {
        logger.info("COPY: Copying resource from '{}' to '{}' (overwrite: {})",
            sourcePath, destinationPath, overwrite);

        MockResource source = mockStorage.get(sourcePath);
        if (source != null) {
            mockStorage.put(destinationPath,
                new MockResource(destinationPath, source.isCollection, source.size, ZonedDateTime.now()));
        }
    }

    public void moveResource(String sourcePath, String destinationPath, boolean overwrite) {
        logger.info("MOVE: Moving resource from '{}' to '{}' (overwrite: {})",
            sourcePath, destinationPath, overwrite);

        MockResource source = mockStorage.get(sourcePath);
        if (source != null) {
            mockStorage.put(destinationPath,
                new MockResource(destinationPath, source.isCollection, source.size, ZonedDateTime.now()));
            mockStorage.remove(sourcePath);
        }
    }

    public String lockResource(String path, String owner) {
        String lockToken = "opaquelocktoken:" + UUID.randomUUID().toString();
        logger.info("LOCK: Locking resource '{}' with token '{}' for owner '{}'", path, lockToken, owner);
        locks.put(path, lockToken);
        return lockToken;
    }

    public void unlockResource(String path, String lockToken) {
        logger.info("UNLOCK: Unlocking resource '{}' with token '{}'", path, lockToken);
        locks.remove(path);
    }

    public boolean resourceExists(String path) {
        return mockStorage.containsKey(path);
    }

    public void updateProperties(String path, Map<String, String> properties) {
        logger.info("PROPPATCH: Updating properties for path '{}': {}", path, properties);
        // Mock implementation - just log the operation
    }

    private String getDisplayName(String path) {
        if ("/".equals(path)) {
            return "Root";
        }
        int lastSlash = path.lastIndexOf('/');
        return lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
    }

    private boolean isDirectChild(String parentPath, String candidatePath) {
        if (candidatePath.equals(parentPath)) {
            return false;
        }
        String normalizedParent = parentPath.endsWith("/") ? parentPath : parentPath + "/";
        if (!candidatePath.startsWith(normalizedParent)) {
            return false;
        }
        String remaining = candidatePath.substring(normalizedParent.length());
        return !remaining.contains("/");
    }

    private static class MockResource {
        String path;
        boolean isCollection;
        long size;
        ZonedDateTime lastModified;

        MockResource(String path, boolean isCollection, long size, ZonedDateTime lastModified) {
            this.path = path;
            this.isCollection = isCollection;
            this.size = size;
            this.lastModified = lastModified;
        }
    }
}
