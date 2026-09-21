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
        if (noteRepository.count() == 0) {
            save(
                    "Vertical slice development",
                    "Ship one thin end-to-end feature at a time instead of finishing layers horizontally.",
                    "vertical-slice-development",
                    """
                    ## Why vertical slices

                    A vertical slice delivers one thin path through the full stack:

                    - UI
                    - API
                    - service
                    - database
                    - back to UI

                    Prefer completing a small readable feature over finishing an entire layer.
                    That keeps the platform shippable after every commit.

                    ```text
                    feature → demo → commit → next feature
                    ```
                    """,
                    1
            );
            save(
                    "JWT for a single-admin site",
                    "Stateless tokens keep the admin API simple when there is only one operator.",
                    "jwt-for-single-admin",
                    """
                    ## Enough auth for one operator

                    For a personal platform with one operator, JWT is enough:

                    1. login once
                    2. send Bearer token on writes
                    3. keep public GETs open

                    > Skip full RBAC until there is a real second role to protect.
                    """,
                    2
            );
            save(
                    "Soft delete before hard delete",
                    "INACTIVE status plus trash restore is safer while the data model is still evolving.",
                    "soft-delete-before-hard-delete",
                    """
                    ## Soft delete first

                    Soft delete keeps recovery cheap while schemas and product rules still change.

                    Trash + restore is usually enough for personal content modules.

                    Hard delete can wait until retention rules are clear.
                    """,
                    3
            );
            return;
        }

        backfillBodyIfMissing(
                "vertical-slice-development",
                """
                ## Why vertical slices

                A vertical slice delivers one thin path through the full stack:

                - UI
                - API
                - service
                - database
                - back to UI

                Prefer completing a small readable feature over finishing an entire layer.
                That keeps the platform shippable after every commit.

                ```text
                feature → demo → commit → next feature
                ```
                """
        );
        backfillBodyIfMissing(
                "jwt-for-single-admin",
                """
                ## Enough auth for one operator

                For a personal platform with one operator, JWT is enough:

                1. login once
                2. send Bearer token on writes
                3. keep public GETs open

                > Skip full RBAC until there is a real second role to protect.
                """
        );
        backfillBodyIfMissing(
                "soft-delete-before-hard-delete",
                """
                ## Soft delete first

                Soft delete keeps recovery cheap while schemas and product rules still change.

                Trash + restore is usually enough for personal content modules.

                Hard delete can wait until retention rules are clear.
                """
        );
    }

    private void save(String title, String summary, String slug, String body, int sort) {
        Note note = new Note();
        note.setTitle(title);
        note.setSummary(summary);
        note.setSlug(slug);
        note.setBody(body.strip());
        note.setSort(sort);
        note.setStatus(PublishStatus.ACTIVE);
        noteRepository.save(note);
    }

    private void backfillBodyIfMissing(String slug, String body) {
        noteRepository.findBySlugAndStatus(slug, PublishStatus.ACTIVE).ifPresent(note -> {
            if (note.getBody() == null || note.getBody().isBlank()) {
                note.setBody(body.strip());
                noteRepository.save(note);
            }
        });
    }
}
