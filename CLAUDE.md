# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A Spring Boot 3.4.0 WebDAV server implementation with mock storage. All WebDAV operations are implemented but data is not persisted - operations are logged to console for testing and development purposes.

## Build and Run Commands

**Build the project:**
```bash
mvn clean install
```

**Run the application:**
```bash
mvn spring-boot:run
```

**Compile only:**
```bash
mvn clean compile
```

The server runs on port 8080 by default (configurable in `src/main/resources/application.properties`).

## Architecture

### Request Flow

1. All HTTP requests are handled by a single controller (`WebDavController`) mapped to `/**`
2. The controller uses a switch statement to dispatch WebDAV methods (PROPFIND, MKCOL, GET, PUT, DELETE, COPY, MOVE, LOCK, UNLOCK, etc.)
3. Each method handler delegates to `MockStorageService` for storage operations
4. XML responses are built using `WebDavXmlBuilder` utility class

### Core Components

**WebDavController** (`controller/WebDavController.java`)
- Single request handler method that dispatches all WebDAV methods
- Extracts path from request URI, handling context path normalization
- Returns appropriate HTTP status codes and WebDAV-specific headers (DAV: 1,2)
- Handles PROPFIND depth header (0, 1, infinity)
- Manages Destination and Overwrite headers for COPY/MOVE operations
- Parses lock request XML to extract owner information

**MockStorageService** (`service/MockStorageService.java`)
- In-memory storage using `HashMap<String, MockResource>`
- Tracks resources with path, isCollection flag, size, and lastModified timestamp
- Separate HashMap for lock tokens
- Does not persist actual file content - GET returns mock strings
- Initializes with root collection at "/"
- Direct child detection for PROPFIND with depth=1

**WebDavXmlBuilder** (`util/WebDavXmlBuilder.java`)
- Builds WebDAV Multi-Status responses (207 status code)
- Generates lock discovery XML responses with opaque lock tokens
- Handles XML escaping for all property values
- Uses DAV: namespace for all WebDAV elements

**Model Classes** (`model/`)
- `WebDavResource`: Represents a WebDAV resource with href and list of properties
- `WebDavProperty`: Simple name-value pair for resource properties

**WebDavConfig** (`config/WebDavConfig.java`)
- Registers HiddenHttpMethodFilter to enable custom HTTP methods (PROPFIND, MKCOL, etc.)

### WebDAV Specifics

- Supports WebDAV compliance levels 1 and 2 (indicated in OPTIONS response)
- Multi-Status responses (207) used for PROPFIND and PROPPATCH
- Lock tokens generated as UUIDs with "opaquelocktoken:" prefix
- Resource properties include: displayname, getcontentlength, getlastmodified, creationdate, resourcetype
- Collections identified by `<D:collection/>` in resourcetype property

### Testing

No test files currently exist in the project. Test WebDAV operations using curl commands (see README.md for examples) or WebDAV clients.
