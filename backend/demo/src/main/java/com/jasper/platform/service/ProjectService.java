package com.jasper.platform.service;

import com.jasper.platform.dto.ProjectResponse;
import com.jasper.platform.dto.ProjectWriteRequest;
import com.jasper.platform.entity.Project;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.ProjectRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listActiveProjects() {
        return projectRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getActiveProject(Long id) {
        return toResponse(findActiveProject(id));
    }

    @Transactional
    public ProjectResponse createProject(ProjectWriteRequest request) {
        Project project = new Project();
        applyWriteRequest(project, request);
        project.setStatus(PublishStatus.ACTIVE);
        Project saved = projectRepository.save(project);
        return toResponse(saved);
    }

    @Transactional
    public ProjectResponse updateProject(Long id, ProjectWriteRequest request) {
        Project project = findActiveProject(id);
        applyWriteRequest(project, request);
        Project saved = projectRepository.save(project);
        return toResponse(saved);
    }

    @Transactional
    public void softDeleteProject(Long id) {
        Project project = findActiveProject(id);
        project.setStatus(PublishStatus.INACTIVE);
        projectRepository.save(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listInactiveProjects() {
        return projectRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProjectResponse restoreProject(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        if (project.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project is not in trash");
        }
        project.setStatus(PublishStatus.ACTIVE);
        Project saved = projectRepository.save(project);
        return toResponse(saved);
    }

    private void applyWriteRequest(Project project, ProjectWriteRequest request) {
        project.setTitle(request.title().trim());
        project.setSummary(blankToNull(request.summary()));
        project.setUrl(blankToNull(request.url()));
        project.setRepoUrl(blankToNull(request.repoUrl()));
        project.setCoverUrl(blankToNull(request.coverUrl()));
        project.setSort(request.sort());
    }

    private Project findActiveProject(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        if (project.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
        return project;
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getTitle(),
                project.getSummary(),
                project.getUrl(),
                project.getRepoUrl(),
                project.getCoverUrl(),
                project.getSort(),
                project.getStatus(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
