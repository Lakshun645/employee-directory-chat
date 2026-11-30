package com.mcp.demo1.chat;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ChatExceptionHandler {

	@ExceptionHandler(ResponseStatusException.class)
	public ProblemDetail handle(ResponseStatusException ex) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(
				HttpStatusCode.valueOf(ex.getStatusCode().value()),
				ex.getReason() == null ? "Request failed." : ex.getReason());
		detail.setTitle(ex.getStatusCode().toString());
		return detail;
	}

}
