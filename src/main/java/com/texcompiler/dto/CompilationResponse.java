package com.texcompiler.dto;

public class CompilationResponse {
  private String requestId;
  private boolean success;
  private String pdfPath;
  private String error;
  private Long documentId;
  private String username;

  // Конструкторы
  public CompilationResponse() {}

  public CompilationResponse(
      String requestId,
      boolean success,
      String pdfPath,
      String error,
      Long documentId,
      String username) {
    this.requestId = requestId;
    this.success = success;
    this.pdfPath = pdfPath;
    this.error = error;
    this.documentId = documentId;
    this.username = username;
  }

  // Геттеры и сеттеры
  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(String requestId) {
    this.requestId = requestId;
  }

  public boolean isSuccess() {
    return success;
  }

  public void setSuccess(boolean success) {
    this.success = success;
  }

  public String getPdfPath() {
    return pdfPath;
  }

  public void setPdfPath(String pdfPath) {
    this.pdfPath = pdfPath;
  }

  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }

  public Long getDocumentId() {
    return documentId;
  }

  public void setDocumentId(Long documentId) {
    this.documentId = documentId;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }
}
