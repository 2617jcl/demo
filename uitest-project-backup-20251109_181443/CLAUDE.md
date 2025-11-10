# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a UI automation testing framework that combines Spring Boot (Java) with Node.js execution engine powered by Midscene AI. The system parses Word documents containing test cases and executes them using AI-powered web automation.

## Development Commands

### Java/Spring Boot
```bash
# Build and run the Spring Boot application
mvn spring-boot:run

# Compile the project
mvn compile

# Run tests
mvn test

# Package the application
mvn package
```

### Node.js Execution Engine
```bash
# Install Node.js dependencies (in scripts/ directory)
cd scripts && npm install

# Install Playwright browsers
cd scripts && npx playwright install chromium
```

## Architecture Overview

### Core Components

**Spring Boot Backend (`src/main/java/com/example/uitest/`)**
- `TestController` - REST API endpoints for test management
- `DocxParserService` - Word document parsing with intelligent step splitting
- `NodeExecutorService` - Java-Node.js process bridge
- Model classes for test cases and execution results

**Node.js Execution Engine (`scripts/`)**
- `run_executor_enhanced.js` - Main test execution script
- Uses Playwright + Midscene AI for browser automation
- Generates HTML reports with screenshots

### Data Flow

1. **Document Upload**: Word document → `DocxParserService` → `TestCase` object
2. **Test Execution**: `TestCase` → `NodeExecutorService` → Node.js script → Browser automation
3. **Results**: Execution results → `ExecutionResult` model → HTML report + JSON response

### Integration Pattern

The system uses **process-based integration** between Java and Node.js:
- Java spawns Node.js processes via `ProcessBuilder`
- Communication via stdin (JSON config) and stdout (structured results)
- Real-time log streaming with special markers `--- RESULT_JSON_START/END ---`
- 5-minute execution timeout with process cleanup

## Key Architectural Decisions

### 1. AI-Powered Test Execution
- **Primary Strategy**: Pure AI-driven element identification using `aiTap`, `aiInput`, `aiAction`
- **No Traditional Locators**: Intentionally avoids CSS selectors/XPath for flexibility
- **Deep Thinking Mode**: Enabled for small/difficult elements with 15s timeout
- **Fallback Strategy**: Uses `aiAction` for complex operations when step parsing fails

### 2. Intelligent Document Parsing
- **Composite Step Splitting**: Multi-priority strategy for complex test descriptions
  - Priority 1: Quote-based splitting (`输入用户名'admin'，密码'123'`)
  - Priority 2: Extended regex patterns for various syntaxes
  - Priority 3: Semantic field recognition
  - Priority 4: Original step as fallback
- **Automatic Verification**: Injects verification steps from expected results
- **URL Extraction**: Automatically detects and extracts URLs from document content

### 3. Error Handling & Reporting
- **Granular Error Tracking**: Global → Step → Document row references
- **Failure Analysis**: Automatic screenshot capture + repair suggestions
- **User-Friendly Messages**: Filters technical details from error reports
- **HTML Reports**: Professional reports with screenshots and statistics

## Service Layer Details

### DocxParserService
- **Dependencies**: Apache POI 5.2.3 for Word document processing
- **Regex Patterns**: Carefully escaped character classes for quote detection
- **Field Name Extraction**: Intelligent context-aware field identification
- **URL Detection**: Extracts URLs from paragraphs and table cells

### NodeExecutorService
- **Process Management**: Spawns Node.js with timeout and cleanup
- **Environment Validation**: Checks Node.js, dependencies, and browser availability
- **JSON Streaming**: Uses Jackson for structured communication
- **Async Support**: Provides both sync and async execution endpoints

## Configuration

### Application Properties (`src/main/resources/application.properties`)
- Debug logging enabled for `com.example.uitest` package
- Customizable log patterns with timestamps and thread info

### Dependencies
- **Java**: Spring Boot 3.5.7, Java 17, Jackson, Apache POI, Lombok
- **Node.js**: @midscene/web 0.30.7, Playwright 1.56.1

## API Endpoints

- `POST /api/test/upload` - Upload and parse Word documents
- `POST /api/test/execute` - Synchronous test execution
- `POST /api/test/execute-async` - Async execution with SSE streaming
- `POST /api/test/upload-and-execute` - Combined workflow
- `GET /api/test/health` - Environment health check
- `GET /api/test/logs/{taskId}` - Real-time log streaming
- `GET /api/test/report/{taskId}` - HTML test report

## Testing Strategy

### Test Instruction Types
- **aiTap**: Click elements using AI identification
- **aiInput**: Input text with target/value separation
- **aiAction**: Complex operations and verification
- **wait**: Time-based delays

### Multi-Input Handling
Complex steps like "输入用户名'admin'，密码'123'" are automatically split into:
1. `输入用户名为「admin」` (aiInput)
2. `输入密码为「123」` (aiInput)

### Verification Steps
Expected results from documents are automatically converted to verification steps using `aiAction`.

## Development Notes

### Regex Pattern Safety
When working with regex patterns in `DocxParserService`, character classes must be properly escaped:
- Use `[\\\\]]` instead of `[\\]` for closing brackets
- Test patterns thoroughly with various quote styles: `"`, `'`, `「`, `」`, `[`, `]`

### Error Message Handling
The system filters technical error details for user-friendliness. When adding new error types, update the `filterUserFriendlyError()` method in the Node.js executor.

### Screenshot Management
Screenshots are automatically captured on failure and stored in timestamped directories under `screenshots/`. Include screenshot paths in error responses for debugging.

## Async Execution Model

For long-running tests, use the async endpoints:
1. `/api/test/execute-async` returns immediately with a taskId
2. Monitor progress via `/api/test/logs/{taskId}` (SSE streaming)
3. Get final results via `/api/test/report/{taskId}` (HTML) or parsed JSON response

This prevents HTTP timeouts and provides real-time execution feedback.