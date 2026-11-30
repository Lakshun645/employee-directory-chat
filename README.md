# Employee Directory Chat

This demo lets users ask questions about the `public.employees` table. Spring AI sends the question to Ollama and exposes a PostgreSQL MCP server's read-only tools to the model. The MCP server runs as a local child process over standard input/output; the Spring Boot app does not implement database queries itself.

## Prerequisites

- Java 17+
- Node.js 22+ (required by `@microsoft/postgres-mcp`)
- PostgreSQL with an `employee-directory` connection profile
- Ollama with the `llama3.1:latest` model

## Configure the PostgreSQL MCP profile (Windows)

Run these commands in PowerShell. The MCP server stores the password in Windows Credential Manager rather than in this project:

```powershell
npx -y @microsoft/postgres-mcp connection add employee-directory "host=localhost port=5432 user=postgres dbname=employee_ai_db" --access-mode ro
npx -y @microsoft/postgres-mcp connection set-password employee-directory
```

Use a database account with only the permissions the assistant needs. The application filters the MCP tools to profile listing, connecting, and read-only queries; it does not expose the server's modification tools to Ollama.

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

Open <http://localhost:8080> and ask a question about the employee directory.
