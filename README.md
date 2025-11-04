# WebDAV Service

A WebDAV implementation with Spring Boot that provides mock implementations of all WebDAV operations.

## Technology Stack

- Java 21 (or higher)
- Spring Boot 3.4.0
- Maven

## Features

This WebDAV service implements all standard WebDAV operations:

- **PROPFIND** - Retrieve properties of resources
- **PROPPATCH** - Modify properties
- **MKCOL** - Create collections (directories)
- **GET** - Retrieve resources
- **PUT** - Upload/update resources
- **DELETE** - Remove resources
- **COPY** - Copy resources
- **MOVE** - Move resources
- **LOCK** - Lock resources (mock)
- **UNLOCK** - Unlock resources (mock)
- **OPTIONS** - Return supported methods

All operations are mocked and log their actions to the console instead of persisting data.

## Building the Project

```bash
mvn clean install
```

## Running the Application

```bash
mvn spring-boot:run
```

The server will start on port 8080.

## Testing the Endpoints

You can test the WebDAV endpoints using curl or any WebDAV client.

### Examples

**Check supported methods:**
```bash
curl -X OPTIONS http://localhost:8080/ -v
```

**Get resource properties:**
```bash
curl -X PROPFIND http://localhost:8080/test.txt -H "Depth: 0" -v
```

**Create a collection:**
```bash
curl -X MKCOL http://localhost:8080/testfolder -v
```

**Upload a file:**
```bash
curl -X PUT http://localhost:8080/test.txt -d "Hello World" -v
```

**Get a file:**
```bash
curl -X GET http://localhost:8080/test.txt -v
```

**Copy a resource:**
```bash
curl -X COPY http://localhost:8080/test.txt -H "Destination: /test-copy.txt" -v
```

**Move a resource:**
```bash
curl -X MOVE http://localhost:8080/test.txt -H "Destination: /test-moved.txt" -v
```

**Delete a resource:**
```bash
curl -X DELETE http://localhost:8080/test.txt -v
```

**Lock a resource:**
```bash
curl -X LOCK http://localhost:8080/test.txt -H "Content-Type: text/xml" -d '<?xml version="1.0" encoding="utf-8" ?><D:lockinfo xmlns:D="DAV:"><D:lockscope><D:exclusive/></D:lockscope><D:locktype><D:write/></D:locktype><D:owner>John Doe</D:owner></D:lockinfo>' -v
```

**Unlock a resource:**
```bash
curl -X UNLOCK http://localhost:8080/test.txt -H "Lock-Token: <opaquelocktoken:XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX>" -v
```

## Project Structure

```
webdav-service/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── example/
│       │           └── webdav/
│       │               ├── WebDavServiceApplication.java    # Main Spring Boot application
│       │               ├── config/
│       │               │   └── WebDavConfig.java           # WebDAV configuration
│       │               ├── controller/
│       │               │   └── WebDavController.java       # WebDAV endpoints
│       │               ├── model/
│       │               │   ├── WebDavResource.java         # Resource model
│       │               │   └── WebDavProperty.java         # Property model
│       │               ├── service/
│       │               │   └── MockStorageService.java     # Mock storage service
│       │               └── util/
│       │                   └── WebDavXmlBuilder.java       # XML response builder
│       └── resources/
│           └── application.properties                      # Application configuration
└── pom.xml                                                 # Maven configuration
```

## Notes

- All operations are mocked and do not persist data
- Operations are logged to the console for testing purposes
- The service supports WebDAV compliance levels 1 and 2
- Lock tokens are generated as UUIDs for mock locking
