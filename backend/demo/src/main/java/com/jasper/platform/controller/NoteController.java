package com.jasper.platform.controller;

import com.jasper.platform.dto.NoteResponse;
import com.jasper.platform.dto.NoteWriteRequest;
import com.jasper.platform.service.NoteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    public List<NoteResponse> listNotes() {
        return noteService.listActiveNotes();
    }

    @GetMapping("/trash")
    public List<NoteResponse> listTrashedNotes() {
        return noteService.listInactiveNotes();
    }

    @GetMapping("/by-slug/{slug}")
    public NoteResponse getNoteBySlug(@PathVariable String slug) {
        return noteService.getActiveNoteBySlug(slug);
    }

    @PostMapping("/{id}/restore")
    public NoteResponse restoreNote(@PathVariable Long id) {
        return noteService.restoreNote(id);
    }

    @GetMapping("/{id}")
    public NoteResponse getNote(@PathVariable Long id) {
        return noteService.getActiveNote(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse createNote(@Valid @RequestBody NoteWriteRequest request) {
        return noteService.createNote(request);
    }

    @PutMapping("/{id}")
    public NoteResponse updateNote(
            @PathVariable Long id,
            @Valid @RequestBody NoteWriteRequest request
    ) {
        return noteService.updateNote(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable Long id) {
        noteService.softDeleteNote(id);
    }
}
