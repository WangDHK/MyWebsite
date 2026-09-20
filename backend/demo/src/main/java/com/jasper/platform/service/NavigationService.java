package com.jasper.platform.service;

import com.jasper.platform.dto.NavigationCategoryResponse;
import com.jasper.platform.dto.NavigationLinkResponse;
import com.jasper.platform.dto.NavigationTreeResponse;
import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.Navigation;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NavCategoryRepository;
import com.jasper.platform.repository.NavigationRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
