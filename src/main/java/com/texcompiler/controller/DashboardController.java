package com.texcompiler.controller;

import com.texcompiler.dto.CompilationRequest;
import com.texcompiler.dto.CompilationResponse;
import com.texcompiler.model.TexDocument;
import com.texcompiler.model.User;
import com.texcompiler.service.KafkaCompilationService;
import com.texcompiler.service.TexDocumentService;
import com.texcompiler.service.UserService;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/dashboard")
public class DashboardController extends BaseController {

  @Autowired private TexDocumentService texDocumentService;

  @Autowired private UserService userService;

  // @Autowired private TexCompilerService texCompilerService;

  @Autowired private KafkaCompilationService kafkaCompilationService;

  @GetMapping("")
  public String dashboard(Model model, Authentication authentication) {
    try {
      User user = getCurrentUser(authentication);
      List<TexDocument> documents = texDocumentService.getUserDocuments(user);
      model.addAttribute("documents", documents != null ? documents : Collections.emptyList());
    } catch (Exception e) {
      model.addAttribute("documents", Collections.emptyList());
      model.addAttribute("error", "Failed to load documents: " + e.getMessage());
    }
    return "dashboard";
  }

  @PostMapping("/save")
  public String saveDocument(
      @RequestParam String title,
      @RequestParam String content,
      @RequestParam(required = false) Long id,
      Authentication authentication) {
    try {
      User user = getCurrentUser(authentication);

      TexDocument document;
      if (id != null) {
        document = texDocumentService.getDocumentByIdAndUser(id, user).orElse(new TexDocument());
      } else {
        document = new TexDocument();
      }

      document.setTitle(title != null && !title.trim().isEmpty() ? title : "Untitled Document");
      document.setContent(content != null ? content : "");
      document.setUser(user);

      texDocumentService.saveDocument(document);
    } catch (Exception e) {
      System.err.println("Error saving document: " + e.getMessage());
    }
    return "redirect:/dashboard";
  }

  @SuppressWarnings("null")
  @PostMapping("/compile")
  @ResponseBody
  public ResponseEntity<?> compileTexToPdf(
      @RequestBody String texContent, Authentication authentication) {
    try {
      User user = getCurrentUser(authentication);
      CompilationRequest request = new CompilationRequest(texContent, user.getUsername(), null);

      CompletableFuture<CompilationResponse> future =
          kafkaCompilationService.sendCompilationRequest(request);
      CompilationResponse response = future.get(60, TimeUnit.SECONDS); // 60 секунд таймаут

      if (!response.isSuccess()) {
        throw new RuntimeException("Compilation failed: " + response.getError());
      }

      @SuppressWarnings("null")
      Resource pdfResource = new FileSystemResource(Paths.get(response.getPdfPath()));

      if (!pdfResource.exists()) {
        throw new RuntimeException("Generated PDF resource does not exist");
      }

      return ResponseEntity.ok()
          .contentType(MediaType.APPLICATION_PDF)
          .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"document.pdf\"")
          .body(pdfResource);

    } catch (Exception e) {
      System.err.println("Compilation error: " + e.getMessage());
      e.printStackTrace();

      Map<String, String> errorResponse = new HashMap<>();
      errorResponse.put("error", "Compilation failed");
      errorResponse.put("message", e.getMessage());
      errorResponse.put("details", "Check server logs for more information");

      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .contentType(MediaType.APPLICATION_JSON)
          .body(errorResponse);
    }
  }

  @PostMapping("/delete/{id}")
  public String deleteDocument(@PathVariable Long id, Authentication authentication) {
    try {
      User user = getCurrentUser(authentication);
      texDocumentService.deleteDocument(id, user);
    } catch (Exception e) {
      System.err.println("Error deleting document: " + e.getMessage());
    }
    return "redirect:/dashboard";
  }

  private User getCurrentUser(Authentication authentication) {
    if (authentication == null) {
      throw new RuntimeException("User not authenticated");
    }
    String username = authentication.getName();
    return userService
        .findByUsername(username)
        .orElseThrow(() -> new RuntimeException("User not found"));
  }

  @GetMapping("/editor")
  public String editor(
      @RequestParam(required = false) Long id, Model model, Authentication authentication) {
    try {
      User user = getCurrentUser(authentication);
      TexDocument document;

      if (id != null) {
        document = texDocumentService.getDocumentByIdAndUser(id, user).orElse(createNewDocument());
      } else {
        document = createNewDocument();
      }

      model.addAttribute("document", document);
    } catch (Exception e) {
      model.addAttribute("document", createNewDocument());
      model.addAttribute("error", "Failed to load document: " + e.getMessage());
    }
    return "editor";
  }

  @PostMapping("/autosave")
  @ResponseBody
  public ResponseEntity<Map<String, Object>> autoSaveDocument(
      @RequestParam String title,
      @RequestParam String content,
      @RequestParam(required = false) Long id,
      Authentication authentication) {

    Map<String, Object> response = new HashMap<>();

    try {
      User user = getCurrentUser(authentication);

      TexDocument document;
      if (id != null && id > 0) {
        document = texDocumentService.getDocumentByIdAndUser(id, user).orElse(new TexDocument());
      } else {
        document = new TexDocument();
      }

      document.setTitle(title != null && !title.trim().isEmpty() ? title : "Untitled Document");
      document.setContent(content != null ? content : "");
      document.setUser(user);

      TexDocument savedDocument = texDocumentService.saveDocument(document);

      response.put("success", true);
      response.put("id", savedDocument.getId());
      response.put(
          "message",
          "Auto-saved at "
              + java.time.LocalTime.now()
                  .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));

      return ResponseEntity.ok(response);

    } catch (Exception e) {
      System.err.println("Auto-save error: " + e.getMessage());
      response.put("success", false);
      response.put("message", "Auto-save failed: " + e.getMessage());
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
  }

  private TexDocument createNewDocument() {
    TexDocument document = new TexDocument();
    document.setContent(getDefaultTex());
    document.setTitle("Untitled Document");
    return document;
  }

  private String getDefaultTex() {
    return "\\documentclass{article}\n"
        + "\\usepackage[utf8]{inputenc}\n"
        + "\\usepackage[russian]{babel}\n"
        + "\\usepackage{amsmath}\n"
        + "\\usepackage{graphicx}\n\n"
        + "\\title{Ваш документ}\n"
        + "\\author{Ваше имя}\n"
        + "\\date{\\today}\n\n"
        + "\\begin{document}\n\n"
        + "\\maketitle\n\n"
        + "\\section{Я уже смешарик}\n"
        + "С вами демон и андроид и андроид\n\n"
        + "\\end{document}";
  }
}
