# Plan: Local RAG Application with SpringAI + HuggingFace

## Context

Build a self-contained Spring Boot 3.4.4 / Java 21 application that answers user questions using LLM inference via HuggingFace API, augmented with a local RAG (Retrieval-Augmented Generation) system. The application is a REST API with a static HTML UI. All RAG data lives in memory but is persisted to and loaded from the local file system. The design is pluggable: document splitting, retrieval strategy, and embedding provider are all defined as interfaces with default implementations. Users can select from available LLM models and document splitters via the UI, which dynamically loads these lists from the API.

---

## 1. Technology Stack

| Concern | Choice | Rationale |
|---|---|---|
| LLM + Embeddings | `spring-ai-openai-spring-boot-starter` pointed at HuggingFace's OpenAI-compatible endpoint (`https://api-inference.huggingface.co/v1`) | HuggingFace supports OpenAI API format; dedicated `spring-ai-huggingface` starter is deprecated in 1.0.x |
| Vector store | SpringAI `SimpleVectorStore` | Built-in in-memory store with `save(File)` / `load(File)` JSON serialization |
| Document metadata | Custom JSON file alongside vector store | Tracks doc IDs, name, embeddingModel, timestamps separately from the vector store |
| UI | Static HTML/CSS/JS served by Spring Boot (`src/main/resources/static/`) | No build step required |
| Serialization | Jackson (already present via `spring-boot-starter-web`) | Standard, no extra dep |

---

## 2. Package Structure

```
src/main/java/com/itera/
├── Main.java
├── config/
│   ├── AppProperties.java           # @ConfigurationProperties("rag")
│   └── AiConfig.java                # ChatClient, EmbeddingModel, SimpleVectorStore beans
├── model/
│   ├── LlmModel.java                # Enum: code, modelName, inferenceProvider
│   └── InferenceProvider.java       # Enum: HUGGING_FACE, OPENAI (with displayName)
├── api/
│   ├── controller/
│   │   ├── ChatController.java      # POST /api/chat
│   │   ├── RagController.java       # /api/rag/** endpoints
│   │   ├── SplitterController.java  # GET /api/splitters, POST /api/splitters/preview
│   │   ├── ModelController.java     # GET /api/models
│   │   └── GlobalExceptionHandler.java
│   └── dto/
│       ├── ChatRequest.java         # record { String question, String modelCode }
│       ├── ChatResponse.java        # record { String answer, List<SourceRef> sources }
│       ├── SourceRef.java           # record { String sourceId, String documentName, String excerpt }
│       ├── DocumentAddRequest.java  # record { String content, String name, Map<String,Object> metadata }
│       ├── DocumentInfo.java        # record { String id, String name, String embeddingModel, int chunkCount, Instant createdAt }
│       ├── RagStatusResponse.java   # record { int documentCount, int chunkCount, String embeddingModel }
│       ├── SplitterInfo.java        # record { String beanName, String displayName, String description }
│       ├── SplitPreviewRequest.java # record { String text, String splitterName, int chunkSize, int chunkOverlap }
│       ├── ChunkInfo.java           # record { int index, String content, int length, Map<String,Object> metadata }
│       └── LlmModelDto.java         # record { String code, String modelName, String inferenceProvider }
├── rag/
│   ├── splitter/
│   │   ├── DocumentSplitter.java           # Interface (+ getName(), getDescription() defaults)
│   │   ├── SplitOptions.java               # record { int chunkSize, int chunkOverlap, String documentId, String documentName, Map<String,Object> metadata }
│   │   ├── FixedSizeDocumentSplitter.java  # @Primary — char windows with overlap
│   │   └── SentenceDocumentSplitter.java   # Splits on sentence boundaries, groups to chunkSize
│   ├── retriever/
│   │   ├── RagRetriever.java               # Interface
│   │   └── SimilarityRagRetriever.java     # Default impl (cosine via SimpleVectorStore)
│   └── embedding/
│       ├── EmbeddingProvider.java          # Interface
│       └── SpringAiEmbeddingProvider.java  # Default impl wrapping SpringAI EmbeddingModel
├── service/
│   ├── LlmService.java              # Builds prompt, calls ChatClient (accepts optional model override)
│   ├── RagService.java              # Retrieves context, exposes embedding model name
│   └── DocumentIngestionService.java # Splits, embeds, stores docs; accepts splitter name
├── store/
│   ├── VectorStoreManager.java      # Wraps SimpleVectorStore, handles load/save
│   └── DocumentRegistry.java       # In-memory Map<String,DocumentInfo> + JSON persistence
└── exception/
    ├── DocumentIngestionException.java
    └── RagException.java

src/main/resources/
├── application.properties
└── static/
    ├── index.html    # Chat UI (model dropdown, question, answer + sources)
    └── rag.html      # RAG management UI (upload, splitter test, document list)
```

---

## 3. Key Interfaces

```java
// rag/splitter/DocumentSplitter.java
public interface DocumentSplitter {
    List<org.springframework.ai.document.Document> split(String text, SplitOptions options);
    default String getName() { return getClass().getSimpleName(); }
    default String getDescription() { return "Document splitter"; }
}

// rag/splitter/SplitOptions.java
public record SplitOptions(
    int chunkSize,
    int chunkOverlap,
    String documentId,
    String documentName,
    Map<String, Object> extraMetadata
) {}

// rag/retriever/RagRetriever.java
public interface RagRetriever {
    List<org.springframework.ai.document.Document> retrieve(String query, int topK);
}

// rag/embedding/EmbeddingProvider.java
public interface EmbeddingProvider {
    float[] embed(String text);
    String getModelName(); // critical: same model embeds both stored chunks and user query
}
```

---

## 4. LLM Model Enum

```java
// model/InferenceProvider.java
public enum InferenceProvider {
    HUGGING_FACE("HuggingFace Inference API"),
    OPENAI("OpenAI API");

    private final String displayName;
}

// model/LlmModel.java
public enum LlmModel {
    MIXTRAL_8X7B(
        "mixtral-8x7b",
        "mistralai/Mixtral-8x7B-Instruct-v0.1",
        InferenceProvider.HUGGING_FACE
    ),
    LLAMA_3_8B(
        "llama-3-8b",
        "meta-llama/Llama-3-8B-Instruct",
        InferenceProvider.HUGGING_FACE
    ),
    MISTRAL_7B(
        "mistral-7b",
        "mistralai/Mistral-7B-Instruct-v0.3",
        InferenceProvider.HUGGING_FACE
    ),
    PHI_3_MINI(
        "phi-3-mini",
        "microsoft/Phi-3-mini-4k-instruct",
        InferenceProvider.HUGGING_FACE
    );

    private final String code;
    private final String modelName;
    private final InferenceProvider inferenceProvider;

    // static lookup: LlmModel.fromCode(String code)
}
```

`GET /api/models` serializes all enum values as `List<LlmModelDto>` where `LlmModelDto` is a record with `code`, `modelName`, `inferenceProvider` (as string displayName).

---

## 5. pom.xml Additions

```xml
<properties>
    <java.version>21</java.version>
    <spring-ai.version>1.0.0</spring-ai.version>
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-bom</artifactId>
            <version>${spring-ai.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <!-- existing: spring-boot-starter, spring-boot-starter-web, spring-boot-starter-test -->

    <!-- SpringAI: OpenAI-compatible client (used for HuggingFace endpoint) -->
    <dependency>
        <groupId>org.springframework.ai</groupId>
        <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
    </dependency>

    <!-- SpringAI: Simple in-memory vector store with JSON persistence -->
    <dependency>
        <groupId>org.springframework.ai</groupId>
        <artifactId>spring-ai-simple-vector-store</artifactId>
    </dependency>
</dependencies>
```

> `spring-ai-simple-vector-store` may be bundled in `spring-ai-core` in some versions; if so, the OpenAI starter pulls it transitively.

---

## 6. application.properties

```properties
# ── HuggingFace via OpenAI-compatible API ──────────────────────────────
spring.ai.openai.api-key=${HUGGINGFACE_API_KEY}
spring.ai.openai.base-url=https://api-inference.huggingface.co/v1

# Default chat model (overridable per-request via LlmModel enum)
spring.ai.openai.chat.options.model=mistralai/Mixtral-8x7B-Instruct-v0.1
spring.ai.openai.chat.options.temperature=0.7
spring.ai.openai.chat.options.max-tokens=1024

# Embedding model
spring.ai.openai.embedding.options.model=BAAI/bge-small-en-v1.5

# ── RAG configuration ──────────────────────────────────────────────────
rag.vector-store.file-path=./data/vector-store.json
rag.document-registry.file-path=./data/documents.json
rag.splitter.chunk-size=500
rag.splitter.chunk-overlap=50
rag.retriever.top-k=5

# ── Multipart file upload ───────────────────────────────────────────────
spring.servlet.multipart.enabled=true
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

---

## 7. REST API Endpoints

```
# Chat
POST   /api/chat                      { question, modelCode? }  → 200 ChatResponse

# Models
GET    /api/models                    → 200 List<LlmModelDto>

# RAG documents
POST   /api/rag/documents             JSON { content, name, metadata? }           → 201 DocumentInfo
POST   /api/rag/documents/upload      multipart: file, splitterName?              → 201 DocumentInfo
GET    /api/rag/documents             → 200 List<DocumentInfo>
DELETE /api/rag/documents/{id}        → 204
GET    /api/rag/status                → 200 RagStatusResponse

# Splitters
GET    /api/splitters                 → 200 List<SplitterInfo>
POST   /api/splitters/preview         { text, splitterName, chunkSize, chunkOverlap } → 200 List<ChunkInfo>
```

---

## 8. Component Detail

### 8.1 `AppProperties` (`@ConfigurationProperties("rag")`)
```java
@ConfigurationProperties("rag")
public record AppProperties(
    VectorStore vectorStore,
    DocumentRegistry documentRegistry,
    Splitter splitter,
    Retriever retriever
) {
    public record VectorStore(String filePath) {}
    public record DocumentRegistry(String filePath) {}
    public record Splitter(int chunkSize, int chunkOverlap) {}
    public record Retriever(int topK) {}
}
```

### 8.2 `AiConfig`
```java
@Configuration
public class AiConfig {
    @Bean
    public SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
    // ChatClient auto-configured by starter
}
```

### 8.3 `FixedSizeDocumentSplitter` — `@Primary` default

Splits text into character windows of `chunkSize` with `chunkOverlap`.

Each chunk's metadata includes:
```
documentId, documentName, chunkIndex, chunkName = "{documentName}_chunk_{index}",
embeddingModel (from EmbeddingProvider), sourceType = "fixed-size"
```

### 8.4 `SentenceDocumentSplitter` — second implementation

Splits on sentence boundaries (`\\.\\s+`, `!\\s+`, `\\?\\s+`, `\\n\\n`), then groups sentences until `chunkSize` chars is reached. Provides a more semantically coherent split for prose documents.

Each chunk carries identical metadata structure as above with `sourceType = "sentence"`.

> Both implementations must be named Spring beans (`@Component` / `@Service`). Spring will inject all of them into `Map<String, DocumentSplitter>` automatically.

### 8.5 `SimilarityRagRetriever`
- `retrieve(query, topK)`: calls `SimpleVectorStore.similaritySearch(SearchRequest.query(query).withTopK(topK))`
- SpringAI's `SimpleVectorStore` embeds the query internally via its configured `EmbeddingModel`

### 8.6 `SpringAiEmbeddingProvider`
- Wraps SpringAI `EmbeddingModel`
- `embed(text)`: `embeddingModel.embed(text)` → `float[]`
- `getModelName()`: reads `spring.ai.openai.embedding.options.model` from `AppProperties` (or injected `@Value`)

### 8.7 `VectorStoreManager`
- Wraps `SimpleVectorStore`
- Startup: `@EventListener(ApplicationReadyEvent.class)` → loads file if exists
- `add(List<Document>)` → `store.add(docs)` then `store.save(file)`
- `delete(String documentId)` → filter by `documentId` metadata, remove, save
- `count()` → approximate via internal map size

### 8.8 `DocumentRegistry`
- `ConcurrentHashMap<String, DocumentInfo>` in memory
- Jackson `ObjectMapper` serializes to/from `rag.document-registry.file-path`
- Load on startup, save after every mutation
- `DocumentInfo` record: `{ id, name, embeddingModel, chunkCount, createdAt }`

### 8.9 `DocumentIngestionService`

```
ingest(content, name, metadata, splitterName):
  1. documentId = UUID
  2. resolve splitter: allSplitters.get(splitterName) ?? defaultSplitter
  3. splitOpts = SplitOptions(chunkSize, chunkOverlap, documentId, name, metadata)
  4. chunks = splitter.split(content, splitOpts)
     — each chunk.metadata includes: documentId, documentName, chunkIndex,
       chunkName, embeddingModel, sourceType
  5. vectorStoreManager.add(chunks)   ← auto-embeds via HuggingFace
  6. registry.register(DocumentInfo(documentId, name, embeddingProvider.getModelName(), chunks.size(), now))
  7. return DocumentInfo

ingestFile(MultipartFile file, splitterName):
  1. content = new String(file.getBytes(), UTF_8)
  2. name = file.getOriginalFilename()
  3. return ingest(content, name, emptyMap, splitterName)
```

### 8.10 `RagService`
```
retrieveContext(query):  ragRetriever.retrieve(query, topK)
getEmbeddingModelName(): embeddingProvider.getModelName()
getStatus():             RagStatusResponse(registry.count(), vectorStoreManager.count(), embeddingProvider.getModelName())
```

### 8.11 `LlmService`
```
chat(question, modelCode):
  1. context = ragService.retrieveContext(question)
  2. systemPrompt = "Answer using only the context below.\n\n" + formatContext(context)
  3. options = modelCode != null
       ? OpenAiChatOptions.builder().model(LlmModel.fromCode(modelCode).getModelName()).build()
       : null
  4. call = chatClient.prompt().system(systemPrompt).user(question)
  5. if options != null: call = call.options(options)
  6. answer = call.call().content()
  7. sources = context.stream().map(d -> SourceRef(d.metadata)).toList()
  8. return ChatResponse(answer, sources)
```

### 8.12 `SplitterController`
```
GET /api/splitters:
  allSplitters.entrySet().stream()
    .map(e -> SplitterInfo(e.getKey(), e.getValue().getName(), e.getValue().getDescription()))
    .toList()

POST /api/splitters/preview:
  splitter = allSplitters.get(request.splitterName()) ?? defaultSplitter
  opts = SplitOptions(request.chunkSize(), request.chunkOverlap(), "preview", "preview", {})
  chunks = splitter.split(request.text(), opts)
  return chunks.stream()
    .map(c -> ChunkInfo(index, c.getContent(), c.getContent().length(), c.getMetadata()))
    .toList()
```

### 8.13 `ModelController`
```
GET /api/models:
  Arrays.stream(LlmModel.values())
    .map(m -> new LlmModelDto(m.getCode(), m.getModelName(), m.getInferenceProvider().getDisplayName()))
    .toList()
```

---

## 9. Chunk Metadata Structure

Every `Document` chunk stored in the vector store carries this metadata map:

| Key | Example | Description |
|---|---|---|
| `documentId` | `"a1b2-..."` | UUID of parent document |
| `documentName` | `"spec.txt"` | Filename or user-provided name |
| `chunkIndex` | `3` | Zero-based position in parent document |
| `chunkName` | `"spec.txt_chunk_3"` | Human-readable chunk identifier |
| `embeddingModel` | `"BAAI/bge-small-en-v1.5"` | Model used for embedding — critical for consistency |
| `sourceType` | `"fixed-size"` | Which splitter produced this chunk |
| `chunkSize` | `500` | Config at ingestion time |

`DocumentInfo` stored in registry includes: `id`, `name`, `embeddingModel`, `chunkCount`, `createdAt`.

---

## 10. Static UI

### `index.html` — Chat UI
- `GET /api/models` on load → populate `<select>` dropdown with model name/code
- Question `<textarea>`, Submit button
- Response: answer text + collapsible "Sources" section showing `documentName`, `chunkName`, excerpt per source
- JS `fetch('POST /api/chat', { question, modelCode })` where `modelCode` comes from dropdown

### `rag.html` — RAG Management UI

**Status bar** (top): `GET /api/rag/status` → shows document count, chunk count, embedding model name

**Add Document** section (two sub-forms):
- *Upload File*: `<input type="file" accept=".txt,.md,.pdf">`, splitter dropdown, chunk size / overlap inputs → `POST /api/rag/documents/upload` (multipart)
- *Paste Text*: textarea, name field, same splitter/size inputs → `POST /api/rag/documents` (JSON)
- Splitter dropdown loaded from `GET /api/splitters`

**Test Splitter** section:
- Splitter dropdown (same `GET /api/splitters`), chunk size / overlap inputs
- Textarea for test text (or file input)
- "Preview" button → `POST /api/splitters/preview`
- Results: numbered list of chunks showing index, char length, and first 200 chars; metadata shown in collapsible detail

**Documents** table:
- Columns: Name | Embedding Model | Chunks | Created | Actions
- `GET /api/rag/documents` on load and after every add/delete
- Delete button → `DELETE /api/rag/documents/{id}` then refresh table

---

## 11. Component Interaction Flows

```
Chat Flow:
  Browser (model selected) → POST /api/chat { question, modelCode }
    → ChatController → LlmService.chat(question, modelCode)
      → RagService.retrieveContext(question)
        → SimilarityRagRetriever → SimpleVectorStore.similaritySearch
      → Build system prompt with context
      → ChatClient.prompt().options(modelOptions).call()  [HuggingFace API]
    ← ChatResponse { answer, sources[{documentName, chunkName, excerpt}] }

File Ingestion Flow:
  Browser → POST /api/rag/documents/upload (multipart: file, splitterName)
    → RagController → DocumentIngestionService.ingestFile(file, splitterName)
      → resolve DocumentSplitter by name (from Map<String, DocumentSplitter>)
      → splitter.split(content, SplitOptions)  → List<Document> with full metadata
      → VectorStoreManager.add(chunks)
          → SimpleVectorStore.add  [embeds via HuggingFace]
          → save vector-store.json
      → DocumentRegistry.register(DocumentInfo)  → save documents.json
    ← 201 DocumentInfo { id, name, embeddingModel, chunkCount, createdAt }

Splitter Preview Flow:
  Browser → POST /api/splitters/preview { text, splitterName, chunkSize, chunkOverlap }
    → SplitterController → lookup splitter by beanName
      → splitter.split(text, opts)
    ← List<ChunkInfo> { index, content, length, metadata }

Startup:
  ApplicationReadyEvent
    → VectorStoreManager.load(vector-store.json)   if file exists
    → DocumentRegistry.load(documents.json)         if file exists
```

---

## 12. Implementation Task Order

| # | Task | Files | Notes |
|---|---|---|---|
| 1 | Update `pom.xml` | `pom.xml` | Add Spring AI BOM, OpenAI starter, vector store |
| 2 | `AppProperties` + `application.properties` | `config/`, `resources/` | Typed config + multipart settings |
| 3 | `InferenceProvider` + `LlmModel` enums | `model/` | code, modelName, provider |
| 4 | `EmbeddingProvider` + `SpringAiEmbeddingProvider` | `rag/embedding/` | Wraps SpringAI EmbeddingModel |
| 5 | `DocumentSplitter` interface + `SplitOptions` | `rag/splitter/` | Interface with getName/getDescription defaults |
| 6 | `FixedSizeDocumentSplitter` (@Primary) + `SentenceDocumentSplitter` | `rag/splitter/` | Two impls for dropdown |
| 7 | `RagRetriever` + `SimilarityRagRetriever` | `rag/retriever/` | Cosine sim via SimpleVectorStore |
| 8 | `AiConfig` | `config/AiConfig.java` | SimpleVectorStore bean |
| 9 | `VectorStoreManager` + `DocumentRegistry` | `store/` | Load/save on startup + mutation |
| 10 | `DocumentIngestionService` | `service/` | Splitter resolution, chunk metadata, persistence |
| 11 | `RagService` | `service/` | Retrieval + status |
| 12 | `LlmService` | `service/` | Per-request model override via ChatOptions |
| 13 | All DTOs | `api/dto/` | Records for all request/response types |
| 14 | `ChatController` + `ModelController` | `api/controller/` | Chat + model listing |
| 15 | `RagController` | `api/controller/` | JSON + multipart upload endpoints |
| 16 | `SplitterController` | `api/controller/` | List splitters + preview |
| 17 | `GlobalExceptionHandler` | `api/controller/` | Unified error responses |
| 18 | `index.html` | `resources/static/` | Chat UI with model dropdown |
| 19 | `rag.html` | `resources/static/` | Upload, splitter test, document table |

---

## 13. Verification

1. Start: `./mvnw spring-boot:run` with `HUGGINGFACE_API_KEY=hf_xxx` in environment
2. `GET /api/models` → returns 4 enum models with code/modelName/provider
3. `GET /api/splitters` → returns 2 entries (`fixedSizeDocumentSplitter`, `sentenceDocumentSplitter`)
4. Open `rag.html` → upload a `.txt` file selecting `sentence` splitter → confirm DocumentInfo returned
5. Click "Preview" with same text + `fixed-size` splitter → compare chunks in UI
6. Open `index.html` → select a model → ask a question → confirm answer references uploaded document
7. Restart app → documents persist; document list shows same entry with correct embeddingModel
8. Delete document → document count drops; question no longer gets context from it
9. `GET /api/rag/status` → `embeddingModel` matches `spring.ai.openai.embedding.options.model`

---

## 14. Key Design Decisions

- **No Lombok**: Java 21 records for DTOs; constructor injection throughout
- **`Map<String, DocumentSplitter>` injection**: Spring auto-populates all `DocumentSplitter` beans by bean name — `SplitterController` and `DocumentIngestionService` both inject this map; adding a new splitter impl requires zero config changes
- **LlmModel as enum**: Compile-time safety; `GET /api/models` serializes enum values so UI is always in sync; per-request model override uses `OpenAiChatOptions.builder().model(...)` passed to `ChatClient`
- **Per-chunk `embeddingModel` metadata**: Enables future migration — if embedding model changes, old chunks carry their original model so queries can warn about mismatch
- **`DocumentRegistry` separate from vector store**: `SimpleVectorStore` tracks raw chunks; registry tracks logical documents (name, model, count) enabling clean per-document deletion and the UI document table
- **Two splitter impls at start**: Makes the UI dropdown immediately useful and demonstrates the pluggable pattern concretely
- **Multipart + JSON dual ingestion**: File upload for real documents, JSON paste for quick testing — both delegate to the same `DocumentIngestionService`
