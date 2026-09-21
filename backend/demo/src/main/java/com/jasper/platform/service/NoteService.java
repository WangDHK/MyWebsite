package com.jasper.platform.service;

import com.jasper.platform.dto.NoteResponse;
import com.jasper.platform.dto.NoteWriteRequest;
import com.jasper.platform.entity.Note;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NoteRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

    @Transactional(readOnly = true)
    public NoteResponse getActiveNote(Long id) {
        return toResponse(findActiveNote(id));
    }

    @Transactional(readOnly = true)
    public NoteResponse getActiveNoteBySlug(String slug) {
        Note note = noteRepository.findBySlugAndStatus(slug, PublishStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        return toResponse(note);
    }

    @Transactional
    public NoteResponse createNote(NoteWriteRequest request) {
        String slug = request.slug().trim();
        if (noteRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slug already exists");
        }
        Note note = new Note();
        applyWriteRequest(note, request, slug);
        note.setStatus(PublishStatus.ACTIVE);
        Note saved = noteRepository.save(note);
        return toResponse(saved);
    }

    @Transactional
    public NoteResponse updateNote(Long id, NoteWriteRequest request) {
        Note note = findActiveNote(id);
        String slug = request.slug().trim();
        if (noteRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slug already exists");
        }
        applyWriteRequest(note, request, slug);
        Note saved = noteRepository.save(note);
        return toResponse(saved);
    }

    @Transactional
    public void softDeleteNote(Long id) {
        Note note = findActiveNote(id);
        note.setStatus(PublishStatus.INACTIVE);
        noteRepository.save(note);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listInactiveNotes() {
        return noteRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NoteResponse restoreNote(Long id) {
        Note note = noteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        if (note.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Note is not in trash");
        }
        note.setStatus(PublishStatus.ACTIVE);
        Note saved = noteRepository.save(note);
        return toResponse(saved);
    }

    private void applyWriteRequest(Note note, NoteWriteRequest request, String slug) {
        note.setTitle(request.title().trim());
        note.setSummary(blankToNull(request.summary()));
        note.setSlug(slug);
        note.setBody(blankToNull(request.body()));
        note.setSort(request.sort());
    }

    private Note findActiveNote(Long id) {
        Note note = noteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        if (note.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found");
        }
        return note;
    }

    private NoteResponse toResponse(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getSummary(),
                note.getSlug(),
                note.getBody(),
                note.getSort(),
                note.getStatus(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
