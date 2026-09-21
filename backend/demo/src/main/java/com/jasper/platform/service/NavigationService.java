package com.jasper.platform.service;

import com.jasper.platform.dto.NavigationCategoryResponse;
import com.jasper.platform.dto.NavigationLinkResponse;
import com.jasper.platform.dto.NavigationTrashLinkResponse;
import com.jasper.platform.dto.NavigationTreeResponse;
import com.jasper.platform.dto.NavigationWriteRequest;
import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.Navigation;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NavCategoryRepository;
import com.jasper.platform.repository.NavigationRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NavigationService {

    private final NavCategoryRepository navCategoryRepository;
    private final NavigationRepository navigationRepository;

    public NavigationService(
            NavCategoryRepository navCategoryRepository,
            NavigationRepository navigationRepository
    ) {
        this.navCategoryRepository = navCategoryRepository;
        this.navigationRepository = navigationRepository;
    }

    @Transactional(readOnly = true)
    public NavigationTreeResponse getNavigationTree() {
        List<NavCategory> categories =
                navCategoryRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE);
        List<Navigation> links =
                navigationRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE);

        Map<Long, List<NavigationLinkResponse>> linksByCategoryId = new LinkedHashMap<>();
        for (Navigation link : links) {
            Long categoryId = link.getCategory().getId();
            linksByCategoryId
                    .computeIfAbsent(categoryId, ignored -> new ArrayList<>())
                    .add(toLinkResponse(link, categoryId));
        }

        List<NavigationCategoryResponse> categoryResponses = categories.stream()
                .map(category -> new NavigationCategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getSort(),
                        category.getStatus(),
                        linksByCategoryId.getOrDefault(category.getId(), List.of())
                ))
                .toList();

        return new NavigationTreeResponse(categoryResponses);
    }

    @Transactional(readOnly = true)
    public NavigationLinkResponse getActiveLink(Long id) {
        Navigation link = findActiveLink(id);
        return toLinkResponse(link, link.getCategory().getId());
    }

    @Transactional
    public NavigationLinkResponse createLink(NavigationWriteRequest request) {
        NavCategory category = findActiveCategory(request.categoryId());
        Navigation link = new Navigation();
        applyWriteRequest(link, request, category);
        link.setStatus(PublishStatus.ACTIVE);
        Navigation saved = navigationRepository.save(link);
        return toLinkResponse(saved, category.getId());
    }

    @Transactional
    public NavigationLinkResponse updateLink(Long id, NavigationWriteRequest request) {
        Navigation link = findActiveLink(id);
        NavCategory category = findActiveCategory(request.categoryId());
        applyWriteRequest(link, request, category);
        Navigation saved = navigationRepository.save(link);
        return toLinkResponse(saved, category.getId());
    }

    @Transactional
    public void softDeleteLink(Long id) {
        Navigation link = findActiveLink(id);
        link.setStatus(PublishStatus.INACTIVE);
        navigationRepository.save(link);
    }

    @Transactional(readOnly = true)
    public List<NavigationTrashLinkResponse> listInactiveLinks() {
        return navigationRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(link -> {
                    NavCategory category = link.getCategory();
                    return new NavigationTrashLinkResponse(
                            link.getId(),
                            link.getName(),
                            link.getDescription(),
                            link.getUrl(),
                            link.getIcon(),
                            category.getId(),
                            category.getName(),
                            category.getStatus(),
                            link.getSort(),
                            link.getStatus()
                    );
                })
                .toList();
    }

    @Transactional
    public NavigationLinkResponse restoreLink(Long id) {
        Navigation link = navigationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Navigation link not found"));
        if (link.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link is not in trash");
        }
        NavCategory category = link.getCategory();
        if (category.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category is inactive; restore the category first"
            );
        }
        link.setStatus(PublishStatus.ACTIVE);
        Navigation saved = navigationRepository.save(link);
        return toLinkResponse(saved, category.getId());
    }

    private void applyWriteRequest(Navigation link, NavigationWriteRequest request, NavCategory category) {
        link.setName(request.name().trim());
        link.setDescription(blankToNull(request.description()));
        link.setUrl(request.url().trim());
        link.setIcon(blankToNull(request.icon()));
        link.setCategory(category);
        link.setSort(request.sort());
    }

    private Navigation findActiveLink(Long id) {
        Navigation link = navigationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Navigation link not found"));
        if (link.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Navigation link not found");
        }
        return link;
    }

    private NavCategory findActiveCategory(Long categoryId) {
        NavCategory category = navCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found"));
        if (category.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is not active");
        }
        return category;
    }

    private NavigationLinkResponse toLinkResponse(Navigation link, Long categoryId) {
        return new NavigationLinkResponse(
                link.getId(),
                link.getName(),
                link.getDescription(),
                link.getUrl(),
                link.getIcon(),
                categoryId,
                link.getSort(),
                link.getStatus()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
