# Doctor AI Assistant

A Spring Boot LangChain4j, RAG, Ollama, MCP application over doctor profiles, built with:

<img width="1911" height="910" alt="image" src="https://github.com/user-attachments/assets/5bd46f2a-0d23-4690-80f5-e6a9b43b3e76" />

- **Java 21** + **Maven**
- **langchain4j** (declarative AI Service + RAG: content retriever + embedding store)
- **Ollama** for local LLM inference (chat) and embeddings — no cloud API key needed
- **MCP Server** (official `io.modelcontextprotocol.sdk:mcp-spring-webmvc`) exposing doctor-search tools to any MCP client (Claude Desktop, Claude Code, etc.)
- **H2** file-based database for the doctor directory
- A simple built-in **chat UI** (`static/index.html`) plus a doctor directory panel

## Architecture

```
Browser UI  ──►  /api/chat        ──►  DoctorRagService (langchain4j AiServices)
                                         │
                                         ├── ChatLanguageModel (Ollama, e.g. llama3.1)
                                         └── ContentRetriever ──► EmbeddingStore (in-memory)
                                                                       ▲
                                                                       │ ingested at startup
                                                                DoctorDataLoader
                                                                       │
                                                                doctors.json ──► H2 (doctors table)

MCP Client  ──►  /mcp/sse , /mcp/message  ──►  McpSyncServer ──► DoctorRepository (H2)
```

The chat endpoint answers natural-language questions using RAG over doctor profiles.
The MCP server exposes the same doctor directory as structured tools
(`search_doctors`, `get_doctor_details`, `list_states`) for any MCP-aware client to call directly.

  ## High-Level Architecture
  ![img_1.png](img_1.png)
```
  Client tier (gray) — two independent entry points into the app: 
  the built-in Browser UI (the chat + directory page) hits the REST controllers directly, 
  and any MCP client (Claude Desktop, Claude Code, etc.) connects over SSE to the MCP server.
  Spring Boot application (blue container) — the app itself has three responsibilities 
  living side by side:
  
  Controllers expose /api/chat and /api/doctors for the UI
  RAG service is the langchain4j AiServices proxy — it turns a chat message into an LLM call 
  augmented with retrieved doctor context, and it's what Controllers delegate to for the chat endpoint
  MCP server exposes the same doctor directory as callable tools (search_doctors, get_doctor_details, 
  list_states), independent of the chat flow, for external MCP clients
  
  Data & model layer (amber container) — the three backing systems:
  
  H2 database holds the structured doctor profiles. Both Controllers (for the directory API) 
  and MCP server tools (not drawn, to keep the diagram uncluttered) query it directly 
  via DoctorRepository
  Ollama runs locally and serves two roles: the chat model (llama3.1) for generating answers, 
  and the embedding model (nomic-embed-text) for turning text into vectors
  Vector store is the in-memory embedding index that RAG's content retriever searches for relevant 
  doctor profiles before augmenting the LLM prompt
  
  One thing not shown as an arrow (to keep the diagram readable): at startup, 
  DoctorDataLoader reads doctors.json into H2, then converts each doctor into a text document 
  and pushes it through Ollama's embedding model into the vector store — that's the ingestion 
  step that makes RAG possible at query time.
```
## Prerequisites

1. **Java 21** and **Maven 3.9+**
2. **Ollama** installed and running: https://ollama.com
   ```bash
   ollama pull llama3.1
   ollama pull nomic-embed-text
   ollama serve   # if not already running as a service
   ```

## Run

```bash
mvn clean package
mvn spring-boot:run
```

The app starts on **http://localhost:8080**.

- Chat UI: http://localhost:8080/
- Doctor REST API: http://localhost:8080/api/doctors
- H2 console: http://localhost:8080/h2-console  (JDBC URL: `jdbc:h2:file:./data/doctordb`, user `sa`, blank password)
- MCP SSE endpoint: http://localhost:8080/mcp/sse
- MCP message endpoint: http://localhost:8080/mcp/message

On first run, `DoctorDataLoader` loads `data/doctors.json` (40 sample doctors across
California, Texas, New York, Florida, and Illinois) into H2, and ingests a text
representation of each profile into the in-memory embedding store used for RAG.

## Connecting an MCP client (e.g. Claude Desktop)

Since this MCP server uses SSE transport (not stdio), point your client at the SSE
endpoint via a proxy/bridge such as `mcp-remote`, similar to how you've wired Claude
Desktop to your Stock AI Bot MCP server:

```json
{
  "mcpServers": {
    "doctor-ai-assistant": {
      "command": "npx",
      "args": ["mcp-remote", "http://localhost:8080/mcp/sse"]
    }
  }
}
```

## Notes on versions

- `langchain4j` / `langchain4j-ollama`: pinned to `0.35.0` in `pom.xml` — bump freely,
  the `AiServices` / `EmbeddingStoreContentRetriever` API has been stable across recent releases.
- `io.modelcontextprotocol.sdk:mcp-spring-webmvc`: the MCP Java SDK is still evolving
  quickly. If Maven resolves a version where a class/method in `DoctorMcpConfig.java`
  has moved, check that version's javadoc — the tool-registration shape (build a
  `Tool` + a handler, wrap as a `SyncToolSpecification`) has stayed consistent.
- Swap `InMemoryEmbeddingStore` for a persistent one (e.g. pgvector, Chroma, or
  Elasticsearch via langchain4j) if you want embeddings to survive restarts, the same
  way your original Spring AI version used `SimpleVectorStore`.

## Extending

- Add appointment booking as a langchain4j `@Tool`-annotated method on a service class
  and register it with `AiServices.builder(...).tools(bookingService)`, mirroring the
  `@Tool` + `JavaMailSender`/AWS SES pattern from your Spring AI project.
- Scale `doctors.json` up to the full 1,500-doctor, 50-state dataset — the loader
  already handles arbitrary JSON size via `PathMatchingResourcePatternResolver`-style
  classpath loading; just point it at multiple state files if you split the data.
