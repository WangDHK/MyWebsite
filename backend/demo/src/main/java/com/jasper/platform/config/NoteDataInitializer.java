package com.jasper.platform.config;

import com.jasper.platform.entity.Note;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NoteRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(6)
public class NoteDataInitializer implements ApplicationRunner {

    private final NoteRepository noteRepository;

    public NoteDataInitializer(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (noteRepository.count() > 0) {
            return;
        }

        save(
                "Vertical slice development",
                "Ship one thin end-to-end feature at a time instead of finishing layers horizontally.",
                "vertical-slice-development",
                1
        );
        save(
                "JWT for a single-admin site",
                "Stateless tokens keep the admin API simple when there is only one operator.",
                "jwt-for-single-admin",
                2
        );
        save(
                "Soft delete before hard delete",
                "INACTIVE status plus trash restore is safer while the data model is still evolving.",
                "soft-delete-before-hard-delete",
                3
        );
    }

    private void save(String title, String summary, String slug, int sort) {
        Note note = new Note();
        note.setTitle(title);
        note.setSummary(summary);
        note.setSlug(slug);
        note.setSort(sort);
        note.setStatus(PublishStatus.ACTIVE);
        noteRepository.save(note);
    }
}
