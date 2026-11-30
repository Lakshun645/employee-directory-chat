package com.mcp.demo1.employee;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

@Component
public class EmployeeTools {

	private static final String SEARCH_SQL = """
			SELECT id, name, department, designation, salary, project, location
			FROM employees
			WHERE (:name = '' OR name ILIKE '%' || :name || '%' ESCAPE '\\')
			  AND (:department = '' OR department ILIKE '%' || :department || '%' ESCAPE '\\')
			  AND (:designation = '' OR designation ILIKE '%' || :designation || '%' ESCAPE '\\')
			  AND (:project = '' OR project ILIKE '%' || :project || '%' ESCAPE '\\')
			  AND (:location = '' OR location ILIKE '%' || :location || '%' ESCAPE '\\')
			ORDER BY id
			LIMIT 20
			""";

	private final JdbcClient jdbc;
	private final ObjectMapper objectMapper;

	public EmployeeTools(JdbcClient jdbc, ObjectMapper objectMapper) {
		this.jdbc = jdbc;
		this.objectMapper = objectMapper;
	}

	@McpTool(name = "search_employees", description = """
			Search the employee directory in PostgreSQL table public.employees.
			Every filter is optional. Pass an empty string to ignore a filter.
			Returns up to 20 employees with id, name, department, designation, salary, project, and location.
			Call this with empty filters to list the directory.
			""")
	public String searchEmployees(
			@McpToolParam(description = "Part of the employee name. Empty string ignores this filter.", required = false) String name,
			@McpToolParam(description = "Part of the department. Empty string ignores this filter.", required = false) String department,
			@McpToolParam(description = "Part of the designation. Empty string ignores this filter.", required = false) String designation,
			@McpToolParam(description = "Part of the project. Empty string ignores this filter.", required = false) String project,
			@McpToolParam(description = "Part of the location. Empty string ignores this filter.", required = false) String location) {
		List<Employee> rows = jdbc.sql(SEARCH_SQL)
				.param("name", like(name))
				.param("department", like(department))
				.param("designation", like(designation))
				.param("project", like(project))
				.param("location", like(location))
				.query((rs, rowNum) -> new Employee(
						rs.getLong("id"),
						rs.getString("name"),
						rs.getString("department"),
						rs.getString("designation"),
						rs.getBigDecimal("salary"),
						rs.getString("project"),
						rs.getString("location")))
				.list();
		if (rows.isEmpty()) {
			return "No employees matched.";
		}
		String json = toJson(rows);
		if (rows.size() == 20) {
			return json + "\nShowing the first 20 matches. Ask for a narrower filter if you need more.";
		}
		return json;
	}

	@McpTool(name = "get_employee", description = "Get one employee from public.employees by numeric id.")
	public String getEmployee(
			@McpToolParam(description = "Employee id", required = true) long id) {
		List<Employee> rows = jdbc.sql("""
				SELECT id, name, department, designation, salary, project, location
				FROM employees
				WHERE id = :id
				""")
				.param("id", id)
				.query((rs, rowNum) -> new Employee(
						rs.getLong("id"),
						rs.getString("name"),
						rs.getString("department"),
						rs.getString("designation"),
						rs.getBigDecimal("salary"),
						rs.getString("project"),
						rs.getString("location")))
				.list();
		if (rows.isEmpty()) {
			return "No employee with id " + id + ".";
		}
		return toJson(rows.get(0));
	}

	private String toJson(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		}
		catch (JacksonException ex) {
			throw new IllegalStateException("Could not write employee data", ex);
		}
	}

	private static String like(String value) {
		if (value == null || value.isBlank()) {
			return "";
		}
		return value.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	public record Employee(long id, String name, String department, String designation, BigDecimal salary,
			String project, String location) {
	}

}
