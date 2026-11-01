# API Security, Reliability, and Data Privacy Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 6)

---

### 1. Threat Model & Security Objectives

The AI microservice receives user-uploaded image binaries and interacts with downstream frontend and backend components. The security architecture addresses the following risks:

1. **Denial of Service (DoS) via Malformed / Gigantic Uploads:** Prevent memory exhaustion from oversized files, decompression bombs, or endless streams.
2. **Arbitrary File Upload & Code Execution:** Ensure uploaded files are strictly validated as legitimate raster images and never executed or written to arbitrary server locations.
3. **Information Disclosure:** Prevent leakage of internal file paths, framework stack traces, model weights paths, or database credentials in client-facing error payloads.
4. **Data Privacy & Image Retention:** Protect smallholder farmer privacy by avoiding persistent storage of personal photographs or geotagged data without explicit opt-in consent.

---

### 2. Implemented Security Controls

#### 2.1 File Ingestion and Payload Size Limits
- **Maximum File Size Enforcement:** Configurable upload limit (`MAX_UPLOAD_SIZE_MB`, default: $10\,\text{MB}$). Uploads exceeding this threshold are immediately rejected with `413 Payload Too Large` before memory allocation.
- **Strict Extension Whitelist:** Only `.jpg`, `.jpeg`, `.png`, and `.webp` extensions are accepted. Executable extensions (`.py`, `.sh`, `.exe`, `.php`, `.jsp`, `.html`) are rejected with `400 Bad Request`.
- **Content-Type & Magic Byte Verification:** Verifies image decoding using `PIL.Image.open(io.BytesIO(contents))` inside an isolated context. Truncated, corrupt, or non-image files raise a clean `400 Bad Request`.

#### 2.2 Volatile In-Memory Processing (Zero-Retention by Default)
- **In-Memory Decoding:** Uploaded images are buffered in volatile memory (`io.BytesIO`) and converted directly into NumPy feature tensors.
- **No Unrestricted Filesystem Writes:** The client cannot supply a destination filesystem path, eliminating Local File Inclusion (LFI) and path traversal (`../`) vulnerabilities.
- **Privacy Assurance:** Raw user images are discarded from memory upon completion of the inference request.

#### 2.3 Error Sanitization & Traceability
- **Request ID Tracking:** Every request is assigned a unique UUIDv4 (`X-Request-ID`), returned in the JSON header and response payload.
- **Generic Client Errors:** Client-facing 500 error responses return a standardized sanitized message:
  ```json
  {
    "error_code": "INTERNAL_SERVER_ERROR",
    "message": "An internal error occurred during request processing. Please try again or contact support.",
    "request_id": "c1f72a6b-871d-4589-9a27-6f8902dbe76e"
  }
  ```
  Full stack traces and exception diagnostics are logged exclusively to the server log stream, never leaked to the client.

#### 2.4 Cross-Origin Resource Sharing (CORS)
- REST endpoints are protected with strict origin filtering:
  `CORS_ORIGINS = http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173`
- Wildcard (`*`) origins with credentials are explicitly prohibited in production configurations.

#### 2.5 Health Check Separation (Liveness vs. Readiness)
- `/health` serves as both a container liveness probe and an AI model readiness check.
- If MobileNetV2, XGBoost, or Ridge models fail to initialize during application startup, the endpoint returns `503 Service Unavailable`, preventing traffic routing to uninitialized replicas.
