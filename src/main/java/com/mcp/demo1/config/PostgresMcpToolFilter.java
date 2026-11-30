package com.mcp.demo1.config;

import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
public class PostgresMcpToolFilter {

	private static final Set<String> ALLOWED_TOOLS = Set.of(
			"postgres_mcp_list_connection_profiles",
			"postgres_mcp_connect",
			"postgres_mcp_query");

	@Bean
	McpToolFilter readOnlyPostgresTools() {
		return (connectionInfo, tool) -> ALLOWED_TOOLS.contains(tool.name());
	}

}
