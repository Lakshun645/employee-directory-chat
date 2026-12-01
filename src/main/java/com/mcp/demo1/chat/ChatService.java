package com.mcp.demo1.chat;

import com.mcp.demo1.config.PostgresMcpConnectionInitializer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {

	static final String SYSTEM = """
			You answer questions about the employee directory stored in PostgreSQL.
			Use the postgres_mcp_query tool for every fact about employees, departments, salaries, projects, or locations.
			Use the active connectionId supplied in the system context exactly as given. Do not guess or construct one.
			Use one read-only SELECT against public.employees. The table columns are id, name, department, designation,
			salary, project, and location. Follow the query tool's input schema exactly; do not put JSON objects or arrays
			inside string values.
			If a query returns no rows, say that you found no matching employees.
			Do not invent employees or numbers, and never modify data.
			Keep the reply short and plain.
			""";

	private static final int MAX_TURNS = 12;

	private final ChatClient chatClient;
	private final SyncMcpToolCallbackProvider mcpTools;
	private final PostgresMcpConnectionInitializer postgresConnection;
	private final Map<String, List<Turn>> conversations = new ConcurrentHashMap<>();

	public ChatService(ChatClient.Builder chatClientBuilder, SyncMcpToolCallbackProvider mcpTools,
			PostgresMcpConnectionInitializer postgresConnection) {
		this.chatClient = chatClientBuilder.build();
		this.mcpTools = mcpTools;
		this.postgresConnection = postgresConnection;
	}

	public ChatResponse reply(String conversationId, String message) {
		String id = (conversationId == null || conversationId.isBlank()) ? UUID.randomUUID().toString() : conversationId;
		List<Turn> history = conversations.computeIfAbsent(id, key -> new ArrayList<>());
		List<Message> prompt = new ArrayList<>();
		synchronized (history) {
			for (Turn turn : history) {
				prompt.add(turn.user() ? new UserMessage(turn.text()) : new AssistantMessage(turn.text()));
			}
		}
		prompt.add(new UserMessage(message));

		String reply = chatClient.prompt()
				.system(SYSTEM + "\nActive PostgreSQL MCP connectionId: " + postgresConnection.connectionId())
				.messages(prompt)
				.tools(mcpTools)
				.call()
				.content();
		if (reply == null || reply.isBlank()) {
			reply = "I could not produce an answer from the employee directory.";
		}

		synchronized (history) {
			history.add(new Turn(true, message));
			history.add(new Turn(false, reply));
			while (history.size() > MAX_TURNS) {
				history.remove(0);
			}
		}
		return new ChatResponse(id, reply);
	}

	private record Turn(boolean user, String text) {
	}

}
