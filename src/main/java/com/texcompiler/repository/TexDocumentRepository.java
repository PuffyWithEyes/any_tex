package com.texcompiler.repository;

import com.texcompiler.model.TexDocument;
import com.texcompiler.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TexDocumentRepository extends JpaRepository<TexDocument, Long> {
  List<TexDocument> findByUserOrderByUpdatedAtDesc(User user);

  Optional<TexDocument> findByIdAndUser(Long id, User user);
}
