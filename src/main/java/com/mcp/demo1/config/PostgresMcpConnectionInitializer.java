package com.mcp.demo1.config;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Component
public class PostgresMcpConnectionInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(PostgresMcpConnectionInitializer.class);
	private static final String CONNECT_TOOL = "postgres_mcp_connect";
	private static final String PROFILE_ID = "employee-directory";

	private final List<McpSyncClient> clients;
	private final ObjectMapper objectMapper;
	private volatile String connectionId;

	public PostgresMcpConnectionInitializer(List<McpSyncClient> clients, ObjectMapper objectMapper) {
		this.clients = clients;
		this.objectMapper = objectMapper;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		McpSyncClient postgresClient = clients.stream()
				.filter(client -> client.listTools().tools().stream().anyMatch(tool -> CONNECT_TOOL.equals(tool.name())))
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("The PostgreSQL MCP connect tool is unavailable."));

		CallToolResult result = postgresClient.callTool(
				new CallToolRequest(CONNECT_TOOL, Map.of("profileId", PROFILE_ID)));
		String text = result.content().stream()
				.filter(TextContent.class::isInstance)
				.map(TextContent.class::cast)
				.map(TextContent::text)
				.reduce((left, right) -> left + "\n" + right)
				.orElse("");

		if (Boolean.TRUE.equals(result.isError())) {
			throw new IllegalStateException("Could not connect PostgreSQL MCP profile '" + PROFILE_ID + "': " + text);
		}

		JsonNode response = objectMapper.readTree(text);
		JsonNode errorMessage = response.findValue("errorMessage");
		if (errorMessage != null && !errorMessage.isNull()) {
			throw new IllegalStateException("Could not connect PostgreSQL MCP profile '" + PROFILE_ID + "': "
					+ errorMessage.asText());
		}

		JsonNode returnedConnectionId = response.findValue("connectionId");
		this.connectionId = returnedConnectionId == null ? "" : returnedConnectionId.asText("");
		if (this.connectionId.isBlank()) {
			throw new IllegalStateException("PostgreSQL MCP connect returned no connectionId: " + text);
		}
		log.info("Connected PostgreSQL MCP profile '{}'", PROFILE_ID);
	}

	public String connectionId() {
		String id = this.connectionId;
		if (id == null || id.isBlank()) {
			throw new IllegalStateException("PostgreSQL MCP connection is not initialized.");
		}
		return id;
	}

}
