package com.texcompiler.service;

import com.texcompiler.dto.CompilationRequest;
import com.texcompiler.dto.CompilationResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaCompilationService {

  private static final Logger logger = LoggerFactory.getLogger(KafkaCompilationService.class);

  private final ConcurrentMap<String, CompletableFuture<CompilationResponse>> pendingRequests =
      new ConcurrentHashMap<>();

  @Autowired private KafkaTemplate<String, Object> kafkaTemplate;

  @Autowired private TexCompilerService texCompilerService;

  @SuppressWarnings("null")
  public CompletableFuture<CompilationResponse> sendCompilationRequest(CompilationRequest request) {
    CompletableFuture<CompilationResponse> future = new CompletableFuture<>();
    pendingRequests.put(request.getRequestId(), future);

    kafkaTemplate
        .send("tex-compilation-requests", request.getRequestId(), request)
        .whenComplete(
            (result, ex) -> {
              if (ex != null) {
                future.completeExceptionally(ex);
                pendingRequests.remove(request.getRequestId());
              }
            });

    return future;
  }

  @KafkaListener(topics = "tex-compilation-responses")
  public void handleCompilationResponse(CompilationResponse response) {
    logger.info("Received compilation response for request: {}", response.getRequestId());

    CompletableFuture<CompilationResponse> future = pendingRequests.remove(response.getRequestId());
    if (future != null) {
      future.complete(response);
    } else {
      logger.warn("No pending request found for response: {}", response.getRequestId());
    }
  }

  @SuppressWarnings("null")
  @KafkaListener(topics = "tex-compilation-requests")
  public void handleCompilationRequest(CompilationRequest request) {
    logger.info(
        "Processing compilation request: {} for user: {}",
        request.getRequestId(),
        request.getUsername());

    try {
      // Используем существующий сервис для компиляции
      String pdfPath = texCompilerService.compileAndSavePdf(request.getTexContent());

      CompilationResponse response =
          new CompilationResponse(
              request.getRequestId(),
              true,
              pdfPath,
              null,
              request.getDocumentId(),
              request.getUsername());

      kafkaTemplate.send("tex-compilation-responses", request.getRequestId(), response);
      logger.info("Successfully processed compilation request: {}", request.getRequestId());

    } catch (Exception e) {
      logger.error("Compilation failed for request: {}", request.getRequestId(), e);

      CompilationResponse response =
          new CompilationResponse(
              request.getRequestId(),
              false,
              null,
              e.getMessage(),
              request.getDocumentId(),
              request.getUsername());

      kafkaTemplate.send("tex-compilation-responses", request.getRequestId(), response);
    }
  }
}
