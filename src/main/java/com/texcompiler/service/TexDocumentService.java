package com.texcompiler.service;

import com.texcompiler.model.TexDocument;
import com.texcompiler.model.User;
import com.texcompiler.repository.TexDocumentRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class TexDocumentService {

  @Autowired private TexDocumentRepository texDocumentRepository;

  public List<TexDocument> getUserDocuments(User user) {
    return texDocumentRepository.findByUserOrderByUpdatedAtDesc(user);
  }

  public Optional<TexDocument> getDocumentByIdAndUser(Long id, User user) {
    return texDocumentRepository.findByIdAndUser(id, user);
  }

  @SuppressWarnings("null")
  public TexDocument saveDocument(TexDocument document) {
    return texDocumentRepository.save(document);
  }

  public void deleteDocument(Long id, User user) {
    Optional<TexDocument> document = texDocumentRepository.findByIdAndUser(id, user);
    document.ifPresent(texDocumentRepository::delete);
  }

  public TexDocument createDocument(String title, String content, User user) {
    TexDocument document = new TexDocument(title, content, user);
    return texDocumentRepository.save(document);
  }
}
