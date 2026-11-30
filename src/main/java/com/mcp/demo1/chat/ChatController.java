package com.mcp.demo1.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ChatController {

	private static final Logger log = LoggerFactory.getLogger(ChatController.class);

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping("/chat")
	public ChatResponse chat(@RequestBody ChatRequest request) {
		if (request == null || request.message() == null || request.message().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is required.");
		}
		try {
			return chatService.reply(request.conversationId(), request.message().trim());
		}
		catch (ResponseStatusException ex) {
			throw ex;
		}
		catch (RuntimeException ex) {
			log.error("Chat request failed", ex);
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"The assistant could not answer. Check that Ollama is running with llama3.1.");
		}
	}

}
