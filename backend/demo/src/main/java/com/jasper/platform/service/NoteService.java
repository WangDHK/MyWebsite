package com.jasper.platform.service;

import com.jasper.platform.dto.NoteResponse;
import com.jasper.platform.entity.Note;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NoteRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {

    private final NoteRepository noteRepository;

    public NoteService(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listActiveNotes() {
        return noteRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    private NoteResponse toResponse(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getSummary(),
                note.getSlug(),
                note.getSort(),
                note.getStatus(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
