package com.jasper.platform.repository;

import com.jasper.platform.entity.Note;
import com.jasper.platform.entity.PublishStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByStatusOrderBySortAscIdAsc(PublishStatus status);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    Optional<Note> findBySlugAndStatus(String slug, PublishStatus status);
}
