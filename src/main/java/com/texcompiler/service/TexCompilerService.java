package com.texcompiler.service;

import java.io.*;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class TexCompilerService {

  private final Path tempDir;

  public TexCompilerService() throws IOException {
    // Используем системную временную директорию
    this.tempDir = Files.createTempDirectory("tex-compiler");

    // Проверим доступность pdflatex
    checkPdflatexAvailability();
  }

  private void checkPdflatexAvailability() {
    try {
      Process process = new ProcessBuilder("pdflatex", "--version").start();
      int exitCode = process.waitFor();
      if (exitCode != 0) {
        throw new RuntimeException("pdflatex is not available. Please install LaTeX.");
      }
    } catch (Exception e) {
      throw new RuntimeException(
          "pdflatex is not available. Please install LaTeX: " + e.getMessage());
    }
  }

  public String compileAndSavePdf(String texContent) throws Exception {
    String jobName = "tex_" + UUID.randomUUID().toString();
    Path texFile = tempDir.resolve(jobName + ".tex");
    Path pdfFile = tempDir.resolve(jobName + ".pdf");

    try {
      // Записываем TeX код в файл
      Files.writeString(texFile, texContent, StandardOpenOption.CREATE);

      // Компилируем с помощью pdflatex
      ProcessBuilder pb =
          new ProcessBuilder(
              "pdflatex",
              "-interaction=nonstopmode",
              "-halt-on-error",
              "-output-directory=" + tempDir.toAbsolutePath(),
              texFile.toAbsolutePath().toString());

      Process process = pb.start();

      // Читаем вывод и ошибки
      Thread outputThread =
          new Thread(
              () -> {
                try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                  String line;
                  while ((line = reader.readLine()) != null) {
                    System.out.println("pdflatex: " + line);
                  }
                } catch (IOException e) {
                  System.err.println("Error reading output: " + e.getMessage());
                }
              });

      Thread errorThread =
          new Thread(
              () -> {
                try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                  String line;
                  while ((line = reader.readLine()) != null) {
                    System.err.println("pdflatex ERROR: " + line);
                  }
                } catch (IOException e) {
                  System.err.println("Error reading errors: " + e.getMessage());
                }
              });

      outputThread.start();
      errorThread.start();

      int exitCode = process.waitFor();
      outputThread.join();
      errorThread.join();

      if (exitCode != 0) {
        throw new RuntimeException("LaTeX compilation failed with exit code: " + exitCode);
      }

      // Даем время для записи файла
      Thread.sleep(1000);

      // Проверяем, что PDF создан
      if (!Files.exists(pdfFile)) {
        Path altPdfFile = findPdfFile(jobName);
        if (altPdfFile != null) {
          pdfFile = altPdfFile;
        } else {
          throw new RuntimeException("PDF file was not generated. Checked: " + pdfFile);
        }
      }

      return pdfFile.toAbsolutePath().toString();

    } catch (Exception e) {
      System.err.println("TeX compilation failed: " + e.getMessage());
      cleanupTempFiles(jobName);
      throw e;
    }
  }

  /** Существующий метод оставляем для обратной совместимости */
  @SuppressWarnings("null")
  public Resource compileTexToPdf(String texContent) throws Exception {
    String pdfPath = compileAndSavePdf(texContent);
    return new FileSystemResource(Paths.get(pdfPath));
  }

  private Path findPdfFile(String jobName) throws IOException {
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(tempDir, "*.pdf")) {
      for (Path path : stream) {
        if (path.toString().contains(jobName) || path.toString().contains("tex")) {
          return path;
        }
      }
    }
    return null;
  }

  private void cleanupTempFiles(String jobName) {
    String[] extensions = {".tex", ".pdf", ".aux", ".log", ".out"};
    for (String ext : extensions) {
      try {
        Path file = tempDir.resolve(jobName + ext);
        Files.deleteIfExists(file);

        // Также попробуем удалить файлы без префикса
        Path altFile = tempDir.resolve("tex" + ext);
        Files.deleteIfExists(altFile);
      } catch (IOException e) {
        System.err.println("Failed to delete temp file: " + e.getMessage());
      }
    }
  }
}
