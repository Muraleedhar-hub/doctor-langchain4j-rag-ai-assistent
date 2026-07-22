package com.doctorai.assistant.mcp;

import com.doctorai.assistant.model.Doctor;
import com.doctorai.assistant.repository.DoctorRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.WebMvcSseServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Exposes the doctor directory as an MCP Server so any MCP client (Claude Desktop,
 * Claude Code, etc.) can discover and call tools like "search_doctors" directly,
 * separate from the RAG chat endpoint.
 *
 * Transport: SSE over Spring MVC (io.modelcontextprotocol.sdk:mcp-spring-webmvc).
 * Once the app is running, point an MCP client at:
 *   http://localhost:8080/mcp/sse   (SSE stream)
 *   http://localhost:8080/mcp/message  (message endpoint)
 *
 * NOTE: The MCP Java SDK is evolving quickly - if class/method names below don't
 * match the version resolved by Maven, check the javadoc for the mcp.version
 * declared in pom.xml and adjust accordingly (the tool-registration pattern itself
 * will stay the same: build a Tool + a handler, wrap in a SyncToolSpecification).
 */
@Configuration
public class DoctorMcpConfig {

    @Autowired
    private DoctorRepository doctorRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    public WebMvcSseServerTransportProvider mcpTransportProvider() {
        return new WebMvcSseServerTransportProvider(objectMapper, "/mcp/message", "/mcp/sse");
    }

    @Bean
    public RouterFunction<ServerResponse> mcpRouterFunction(WebMvcSseServerTransportProvider transportProvider) {
        return transportProvider.getRouterFunction();
    }

    @Bean
    public McpSyncServer mcpSyncServer(WebMvcSseServerTransportProvider transportProvider) {
        McpSyncServer server = McpServer.sync(transportProvider)
                .serverInfo("doctor-ai-assistant", "1.0.0")
                .capabilities(McpSchema.ServerCapabilities.builder()
                        .tools(true)
                        .build())
                .tools(
                searchDoctorsTool(),
                getDoctorDetailsTool(),
                listStatesTool()
        )
                .build();
        return server;
    }

    private McpServerFeatures.SyncToolSpecification searchDoctorsTool() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "search_doctors",
                "Search doctors by specialty and/or US state. Returns matching doctor profiles.",
                """
                {
                  "type": "object",
                  "properties": {
                    "specialty": { "type": "string", "description": "Medical specialty, e.g. Cardiology" },
                    "state": { "type": "string", "description": "US state, e.g. California" }
                  }
                }
                """
        );

        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, arguments) -> {
            String specialty = arguments.get("specialty") != null ? arguments.get("specialty").toString() : null;
            String state = arguments.get("state") != null ? arguments.get("state").toString() : null;

            List<Doctor> results;
            if (specialty != null && state != null) {
                results = doctorRepository.findBySpecialtyIgnoreCaseAndStateIgnoreCase(specialty, state);
            } else if (specialty != null) {
                results = doctorRepository.findBySpecialtyIgnoreCase(specialty);
            } else if (state != null) {
                results = doctorRepository.findByStateIgnoreCase(state);
            } else {
                results = doctorRepository.findAll();
            }

            String summary = results.stream()
                    .map(d -> "#%d %s - %s in %s, %s (%s), rating %.1f".formatted(
                            d.getId(), d.getFullName(), d.getSpecialty(), d.getCity(), d.getState(),
                            d.getHospital(), d.getRating() == null ? 0.0 : d.getRating()))
                    .collect(Collectors.joining("\n"));

            String text = results.isEmpty() ? "No matching doctors found." : summary;
            return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent(text)), false);
        });
    }

    private McpServerFeatures.SyncToolSpecification getDoctorDetailsTool() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "get_doctor_details",
                "Get full profile details for a single doctor by their id.",
                """
                {
                  "type": "object",
                  "properties": {
                    "doctorId": { "type": "integer", "description": "The doctor's numeric id" }
                  },
                  "required": ["doctorId"]
                }
                """
        );

        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, arguments) -> {
            Object idObj = arguments.get("doctorId");
            if (idObj == null) {
                return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent("doctorId is required")), true);
            }
            Long id = Long.valueOf(idObj.toString());
            Doctor d = doctorRepository.findById(id).orElse(null);
            if (d == null) {
                return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent("No doctor found with id " + id)), true);
            }
            return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent(d.toRagText())), false);
        });
    }

    private McpServerFeatures.SyncToolSpecification listStatesTool() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "list_states",
                "List the distinct US states covered in the doctor directory.",
                """
                { "type": "object", "properties": {} }
                """
        );

        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, arguments) -> {
            String states = doctorRepository.findAll().stream()
                    .map(Doctor::getState)
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining(", "));
            return new McpSchema.CallToolResult(List.of(new McpSchema.TextContent(states)), false);
        });
    }
}
