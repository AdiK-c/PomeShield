package com.pomegranate.backend.client.ai;

import com.pomegranate.backend.client.ai.dto.AiExplainResponse;
import com.pomegranate.backend.client.ai.dto.AiHealthResponse;
import com.pomegranate.backend.client.ai.dto.AiInfoResponse;
import com.pomegranate.backend.client.ai.dto.AiPredictResponse;
import com.pomegranate.backend.exception.AiServiceException;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class DefaultAiServiceClient implements AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultAiServiceClient.class);

    private final WebClient webClient;
    private final String baseUrl;
    private final int readTimeoutMs;

    public DefaultAiServiceClient(
            @Value("${app.ai-service.base-url:http://localhost:8000}") String baseUrl,
            @Value("${app.ai-service.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${app.ai-service.read-timeout-ms:30000}") int readTimeoutMs) {
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.readTimeoutMs = readTimeoutMs;

        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                .responseTimeout(Duration.ofMillis(readTimeoutMs))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS)));

        this.webClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.USER_AGENT, "Pomegranate-SpringBoot-Backend/1.0")
                .build();
    }

    @Override
    public AiHealthResponse checkHealth() {
        try {
            return webClient.get()
                    .uri("/health")
                    .retrieve()
                    .bodyToMono(AiHealthResponse.class)
                    .block(Duration.ofMillis(readTimeoutMs));
        } catch (Exception ex) {
            log.warn("AI service health check probe failed: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public AiInfoResponse getInfo() {
        try {
            return webClient.get()
                    .uri("/api/v1/info")
                    .retrieve()
                    .bodyToMono(AiInfoResponse.class)
                    .block(Duration.ofMillis(readTimeoutMs));
        } catch (Exception ex) {
            log.warn("AI service info probe failed: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public AiPredictResponse predict(byte[] imageBytes, String filename, String language, String requestId) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Image payload must not be null or empty");
        }

        String safeFilename = (filename != null && !filename.isBlank()) ? filename : "upload.jpg";
        String traceId = (requestId != null && !requestId.isBlank()) ? requestId : UUID.randomUUID().toString();
        String langParam = ("mr".equalsIgnoreCase(language)) ? "mr" : "en";

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return safeFilename;
            }
        };
        bodyBuilder.part("file", resource, MediaType.IMAGE_JPEG);

        try {
            log.info("Dispatching image scan to AI service [traceId={}, bytes={}, lang={}]", traceId, imageBytes.length, langParam);
            return webClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/predict")
                            .queryParam("lang", langParam)
                            .build())
                    .header("X-Request-ID", traceId)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(bodyBuilder.build()))
                    .retrieve()
                    .bodyToMono(AiPredictResponse.class)
                    .block(Duration.ofMillis(readTimeoutMs));
        } catch (WebClientResponseException ex) {
            log.error("AI service HTTP error [traceId={}, status={}]: {}", traceId, ex.getStatusCode(), ex.getResponseBodyAsString());
            HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
            throw new AiServiceException("AI diagnostic service returned error: " + ex.getStatusText(), status);
        } catch (WebClientRequestException ex) {
            log.error("AI service connection failure [traceId={}]: {}", traceId, ex.getMessage());
            if (isTimeoutException(ex)) {
                throw new AiServiceException("AI diagnostic service request timed out after " + (readTimeoutMs / 1000) + " seconds. Model inference took longer than expected.", HttpStatus.GATEWAY_TIMEOUT);
            }
            throw new AiServiceException("AI diagnostic service is unreachable or connection timed out", HttpStatus.SERVICE_UNAVAILABLE);
        } catch (Exception ex) {
            if (isTimeoutException(ex)) {
                log.error("AI service read timeout [traceId={}, timeoutMs={}]: {}", traceId, readTimeoutMs, ex.getMessage());
                throw new AiServiceException("AI diagnostic service request timed out after " + (readTimeoutMs / 1000) + " seconds. Model inference took longer than expected.", HttpStatus.GATEWAY_TIMEOUT);
            }
            log.error("AI service unexpected invocation failure [traceId={}]: {}", traceId, ex.getMessage());
            throw new AiServiceException("AI diagnostic service execution failed: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public AiPredictResponse predict(byte[] imageBytes, String filename, String language, String requestId, String organ) {
        if (organ == null || organ.isBlank() || "FRUIT".equalsIgnoreCase(organ)) {
            return predict(imageBytes, filename, language, requestId);
        }

        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Image payload must not be null or empty");
        }

        String safeFilename = (filename != null && !filename.isBlank()) ? filename : "upload.jpg";
        String traceId = (requestId != null && !requestId.isBlank()) ? requestId : UUID.randomUUID().toString();
        String langParam = ("mr".equalsIgnoreCase(language)) ? "mr" : "en";
        String organParam = "LEAF";

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return safeFilename;
            }
        };
        bodyBuilder.part("file", resource, MediaType.IMAGE_JPEG);

        try {
            log.info("Dispatching image scan to AI service [traceId={}, bytes={}, organ={}, lang={}]", traceId, imageBytes.length, organParam, langParam);
            return webClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/predict")
                            .queryParam("organ", organParam)
                            .queryParam("lang", langParam)
                            .build())
                    .header("X-Request-ID", traceId)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(bodyBuilder.build()))
                    .retrieve()
                    .bodyToMono(AiPredictResponse.class)
                    .block(Duration.ofMillis(readTimeoutMs));
        } catch (WebClientResponseException ex) {
            log.error("AI service HTTP error [traceId={}, status={}]: {}", traceId, ex.getStatusCode(), ex.getResponseBodyAsString());
            HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
            throw new AiServiceException("AI diagnostic service returned error: " + ex.getStatusText(), status);
        } catch (WebClientRequestException ex) {
            log.error("AI service connection failure [traceId={}]: {}", traceId, ex.getMessage());
            if (isTimeoutException(ex)) {
                throw new AiServiceException("AI diagnostic service request timed out after " + (readTimeoutMs / 1000) + " seconds. Model inference took longer than expected.", HttpStatus.GATEWAY_TIMEOUT);
            }
            throw new AiServiceException("AI diagnostic service is unreachable or connection timed out", HttpStatus.SERVICE_UNAVAILABLE);
        } catch (Exception ex) {
            if (isTimeoutException(ex)) {
                log.error("AI service read timeout [traceId={}, timeoutMs={}]: {}", traceId, readTimeoutMs, ex.getMessage());
                throw new AiServiceException("AI diagnostic service request timed out after " + (readTimeoutMs / 1000) + " seconds. Model inference took longer than expected.", HttpStatus.GATEWAY_TIMEOUT);
            }
            log.error("AI service unexpected invocation failure [traceId={}]: {}", traceId, ex.getMessage());
            throw new AiServiceException("AI diagnostic service execution failed: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public AiExplainResponse explain(byte[] imageBytes, String filename, String targetClass, String requestId) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Image payload must not be null or empty");
        }

        String safeFilename = (filename != null && !filename.isBlank()) ? filename : "upload.jpg";
        String traceId = (requestId != null && !requestId.isBlank()) ? requestId : UUID.randomUUID().toString();

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return safeFilename;
            }
        };
        bodyBuilder.part("file", resource, MediaType.IMAGE_JPEG);

        try {
            return webClient.post()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/api/v1/explain");
                        if (targetClass != null && !targetClass.isBlank()) {
                            uriBuilder.queryParam("target_class", targetClass);
                        }
                        return uriBuilder.build();
                    })
                    .header("X-Request-ID", traceId)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(bodyBuilder.build()))
                    .retrieve()
                    .bodyToMono(AiExplainResponse.class)
                    .block(Duration.ofMillis(readTimeoutMs));
        } catch (Exception ex) {
            if (isTimeoutException(ex)) {
                log.warn("AI explainability generation timed out [traceId={}, timeoutMs={}]: {}", traceId, readTimeoutMs, ex.getMessage());
                throw new AiServiceException("Explanation generation timed out after " + (readTimeoutMs / 1000) + " seconds", HttpStatus.GATEWAY_TIMEOUT);
            }
            log.warn("AI explainability generation failed [traceId={}]: {}", traceId, ex.getMessage());
            throw new AiServiceException("Explanation generation failed: " + ex.getMessage(), HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private boolean isTimeoutException(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        if (throwable instanceof java.util.concurrent.TimeoutException ||
                throwable instanceof io.netty.handler.timeout.ReadTimeoutException) {
            return true;
        }
        String msg = throwable.getMessage();
        if (msg != null && (msg.contains("Timeout on blocking read") || msg.toLowerCase().contains("timed out"))) {
            return true;
        }
        return isTimeoutException(throwable.getCause());
    }

    @Override
    public String getBaseUrl() {
        return baseUrl;
    }
}
