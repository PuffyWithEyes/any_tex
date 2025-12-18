package com.texcompiler.dto;

import java.util.UUID;

public class CompilationRequest {
  private String requestId;
  private String texContent;
  private String username;
  private Long documentId;

  public CompilationRequest() {
    this.requestId = UUID.randomUUID().toString();
  }

  public CompilationRequest(String texContent, String username, Long documentId) {
    this();
    this.texContent = texContent;
    this.username = username;
    this.documentId = documentId;
  }

  // Геттеры и сеттеры
  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(String requestId) {
    this.requestId = requestId;
  }

  public String getTexContent() {
    return texContent;
  }

  public void setTexContent(String texContent) {
    this.texContent = texContent;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public Long getDocumentId() {
    return documentId;
  }

  public void setDocumentId(Long documentId) {
    this.documentId = documentId;
  }
}
