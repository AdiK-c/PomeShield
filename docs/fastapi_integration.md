# FastAPI AI Microservice Integration Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 7)

---

### 1. Integration Architecture

Spring Boot integrates with the FastAPI AI microservice over HTTP/1.1 using Spring Framework's reactive `WebClient` wrapped within a typed interface `AiServiceClient`.

```text
[Spring Boot Backend]
       │
       ▼  (AiServiceClient Interface)
[DefaultAiServiceClient]
       │
       │─── GET  /health           (Readiness & Model Status Probe)
       │─── GET  /api/v1/info      (Capabilities & Limitations)
       │─── POST /api/v1/predict   (Multipart Image Inference & Policy Gating)
       │─── POST /api/v1/explain   (Grad-CAM Saliency Map Generation)
       ▼
[FastAPI AI Microservice :8000]
```

---

### 2. Configuration Settings

| Property Key | Environment Variable | Default Value | Description |
| :--- | :--- | :--- | :--- |
| `app.ai-service.base-url` | `AI_SERVICE_BASE_URL` | `http://localhost:8000` | Target URL where FastAPI is listening. |
| `app.ai-service.connect-timeout-ms` | `AI_SERVICE_CONNECT_TIMEOUT_MS` | `5000` | Connection establishment timeout (5s). |
| `app.ai-service.read-timeout-ms` | `AI_SERVICE_READ_TIMEOUT_MS` | `15000` | Socket read / response timeout (15s). |

---

### 3. Payload Contracts & Safe Image Streaming

#### 3.1 Prediction Invocation (`predict`)
- **Method:** `POST /api/v1/predict?lang={lang}`
- **Content-Type:** `multipart/form-data`
- **Tracing Header:** `X-Request-ID: <uuid>`
- **Body Part:** `file` (binary JPEG/PNG byte buffer streamed via `ByteArrayResource`).
- **Response Mapping:** Fully deserialized into `AiPredictResponse` containing XGBoost multiclass probabilities, Ridge raw decision margin scores, decision policy agreement status, and ICAR-NRCP advisory summary.

#### 3.2 Explainability Invocation (`explain`)
- **Method:** `POST /api/v1/explain?target_class={class}`
- **Content-Type:** `multipart/form-data`
- **Tracing Header:** `X-Request-ID: <uuid>`
- **Response Mapping:** Deserialized into `AiExplainResponse` containing Base64-encoded Grad-CAM PNG heatmap, activation diagnostics, and XAI limitations.

---

### 4. Failure Modes & Graceful Degradation

1. **FastAPI Offline / Unreachable (`WebClientRequestException`):**
   - Intercepted by `DefaultAiServiceClient`.
   - Throws `AiServiceException("AI diagnostic service is unreachable or connection timed out", HttpStatus.SERVICE_UNAVAILABLE)`.
   - Handled by `GlobalExceptionHandler` returning HTTP 503.
   - **Critical Safety Rule:** Spring Boot **never** fabricates a prediction or marks an unanalyzed scan as completed when AI inference fails.

2. **FastAPI Internal Processing Error (`WebClientResponseException`):**
   - Propagates HTTP status from FastAPI (e.g. HTTP 415 for corrupted image, HTTP 422 for malformed upload).
   - Error messages are sanitized to prevent internal path leakage.

3. **Read Timeout (`ReadTimeoutException`):**
   - Triggered if CNN extraction + XGBoost/Ridge inference exceeds 15 seconds.
   - Handled with HTTP 504 Gateway Timeout or 503 Service Unavailable.
