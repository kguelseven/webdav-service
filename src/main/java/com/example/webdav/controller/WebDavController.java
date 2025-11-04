package com.example.webdav.controller;

import com.example.webdav.model.WebDavResource;
import com.example.webdav.service.MockStorageService;
import com.example.webdav.util.WebDavXmlBuilder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/**")
public class WebDavController {

    private static final Logger logger = LoggerFactory.getLogger(WebDavController.class);

    @Autowired
    private MockStorageService storageService;

    @RequestMapping
    public void handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String method = request.getMethod();
        String path = getRequestPath(request);

        logger.info("{}: Request for path '{}'", method, path);

        switch (method) {
            case "OPTIONS" -> handleOptions(request, response);
            case "PROPFIND" -> handlePropfind(request, response);
            case "PROPPATCH" -> handleProppatch(request, response);
            case "MKCOL" -> handleMkcol(request, response);
            case "GET" -> handleGet(request, response);
            case "PUT" -> handlePut(request, response);
            case "DELETE" -> handleDelete(request, response);
            case "COPY" -> handleCopy(request, response);
            case "MOVE" -> handleMove(request, response);
            case "LOCK" -> handleLock(request, response);
            case "UNLOCK" -> handleUnlock(request, response);
            default -> {
                response.setStatus(HttpStatus.METHOD_NOT_ALLOWED.value());
                response.getWriter().write("Method not supported: " + method);
            }
        }
    }

    private void handleOptions(HttpServletRequest request, HttpServletResponse response) {
        logger.info("OPTIONS: Returning supported WebDAV methods");

        response.setHeader("Allow", "OPTIONS, GET, HEAD, POST, PUT, DELETE, TRACE, COPY, MOVE, MKCOL, PROPFIND, PROPPATCH, LOCK, UNLOCK");
        response.setHeader("DAV", "1, 2");
        response.setHeader("MS-Author-Via", "DAV");
        response.setStatus(HttpStatus.OK.value());
    }

    private void handlePropfind(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = getRequestPath(request);
        String depth = request.getHeader("Depth");
        if (depth == null) {
            depth = "0";
        }

        logger.info("PROPFIND: Request for path '{}' with depth '{}'", path, depth);

        List<WebDavResource> resources;
        if ("1".equals(depth) || "infinity".equalsIgnoreCase(depth)) {
            resources = storageService.getResourceWithChildren(path);
        } else {
            resources = List.of(storageService.getResource(path, 0));
        }

        String responseXml = WebDavXmlBuilder.buildMultiStatusResponse(resources);

        response.setStatus(207); // Multi-Status
        response.setContentType(MediaType.APPLICATION_XML_VALUE);
        response.getWriter().write(responseXml);
    }

    private void handleProppatch(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = getRequestPath(request);
        logger.info("PROPPATCH: Request for path '{}'", path);

        // Mock implementation - parse and log properties
        Map<String, String> properties = new HashMap<>();
        properties.put("displayname", "Updated Resource");

        storageService.updateProperties(path, properties);

        WebDavResource resource = storageService.getResource(path, 0);
        String responseXml = WebDavXmlBuilder.buildMultiStatusResponse(List.of(resource));

        response.setStatus(207); // Multi-Status
        response.setContentType(MediaType.APPLICATION_XML_VALUE);
        response.getWriter().write(responseXml);
    }

    private void handleMkcol(HttpServletRequest request, HttpServletResponse response) {
        String path = getRequestPath(request);
        logger.info("MKCOL: Request to create collection at path '{}'", path);

        if (storageService.resourceExists(path)) {
            logger.warn("MKCOL: Collection already exists at path '{}'", path);
            response.setStatus(HttpStatus.METHOD_NOT_ALLOWED.value());
            return;
        }

        storageService.createCollection(path);
        response.setStatus(HttpStatus.CREATED.value());
    }

    private void handleGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = getRequestPath(request);
        logger.info("GET: Request for path '{}'", path);

        byte[] content = storageService.getResourceContent(path);
        if (content == null) {
            logger.warn("GET: Resource not found at path '{}'", path);
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return;
        }

        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.TEXT_PLAIN_VALUE);
        response.getOutputStream().write(content);
    }

    private void handlePut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = getRequestPath(request);
        logger.info("PUT: Request to upload resource at path '{}'", path);

        byte[] content = request.getInputStream().readAllBytes();

        boolean existed = storageService.resourceExists(path);
        storageService.createOrUpdateResource(path, content);

        response.setStatus(existed ? HttpStatus.NO_CONTENT.value() : HttpStatus.CREATED.value());
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response) {
        String path = getRequestPath(request);
        logger.info("DELETE: Request to delete resource at path '{}'", path);

        if (!storageService.resourceExists(path)) {
            logger.warn("DELETE: Resource not found at path '{}'", path);
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return;
        }

        storageService.deleteResource(path);
        response.setStatus(HttpStatus.NO_CONTENT.value());
    }

    private void handleCopy(HttpServletRequest request, HttpServletResponse response) {
        String sourcePath = getRequestPath(request);
        String destination = request.getHeader("Destination");
        String overwrite = request.getHeader("Overwrite");

        if (overwrite == null) {
            overwrite = "T";
        }

        logger.info("COPY: Request to copy from '{}' to '{}'", sourcePath, destination);

        boolean shouldOverwrite = "T".equalsIgnoreCase(overwrite);

        if (!shouldOverwrite && storageService.resourceExists(destination)) {
            logger.warn("COPY: Destination '{}' exists and overwrite is false", destination);
            response.setStatus(HttpStatus.PRECONDITION_FAILED.value());
            return;
        }

        storageService.copyResource(sourcePath, destination, shouldOverwrite);
        response.setStatus(HttpStatus.CREATED.value());
    }

    private void handleMove(HttpServletRequest request, HttpServletResponse response) {
        String sourcePath = getRequestPath(request);
        String destination = request.getHeader("Destination");
        String overwrite = request.getHeader("Overwrite");

        if (overwrite == null) {
            overwrite = "T";
        }

        logger.info("MOVE: Request to move from '{}' to '{}'", sourcePath, destination);

        boolean shouldOverwrite = "T".equalsIgnoreCase(overwrite);

        if (!shouldOverwrite && storageService.resourceExists(destination)) {
            logger.warn("MOVE: Destination '{}' exists and overwrite is false", destination);
            response.setStatus(HttpStatus.PRECONDITION_FAILED.value());
            return;
        }

        storageService.moveResource(sourcePath, destination, shouldOverwrite);
        response.setStatus(HttpStatus.CREATED.value());
    }

    private void handleLock(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = getRequestPath(request);

        // Read request body to extract owner
        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String owner = extractOwnerFromLockRequest(body);

        logger.info("LOCK: Request to lock resource at path '{}' for owner '{}'", path, owner);

        String lockToken = storageService.lockResource(path, owner);
        String responseXml = WebDavXmlBuilder.buildLockDiscoveryResponse(lockToken, owner);

        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_XML_VALUE);
        response.setHeader("Lock-Token", "<" + lockToken + ">");
        response.getWriter().write(responseXml);
    }

    private void handleUnlock(HttpServletRequest request, HttpServletResponse response) {
        String path = getRequestPath(request);
        String lockToken = request.getHeader("Lock-Token");

        logger.info("UNLOCK: Request to unlock resource at path '{}' with token '{}'", path, lockToken);

        // Remove angle brackets if present
        String cleanToken = lockToken != null ? lockToken.replaceAll("[<>]", "") : "";
        storageService.unlockResource(path, cleanToken);

        response.setStatus(HttpStatus.NO_CONTENT.value());
    }

    private String getRequestPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();

        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        // Ensure path starts with /
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        return path;
    }

    private String extractOwnerFromLockRequest(String body) {
        if (body == null || body.isEmpty()) {
            return "anonymous";
        }
        // Simple extraction - in real implementation, parse XML properly
        int ownerStart = body.indexOf("<D:owner>");
        int ownerEnd = body.indexOf("</D:owner>");
        if (ownerStart >= 0 && ownerEnd > ownerStart) {
            return body.substring(ownerStart + 9, ownerEnd).trim();
        }
        return "anonymous";
    }
}
