package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchSummaryDTO;
import lombok.Builder;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Defines curated signature resort experiences and maps them to branch collections
 * so homepage experience tabs route directly to matching properties and filtered views.
 */
@Component("experienceCatalog")
public class BranchExperienceCatalog {

    private final I18nTextService i18nTextService;

    public BranchExperienceCatalog(I18nTextService i18nTextService) {
        this.i18nTextService = i18nTextService;
    }

    private static final List<ExperienceDefinition> DEFINITIONS = List.of(
        new ExperienceDefinition(
            "wellness",
            1,
            Set.of("sanctuary", "heritage", "residence"),
            "home.exp.tab1.tag",
            "home.exp.tab1.title",
            "home.exp.tab1.sub",
            "home.exp.tab1.kicker",
            "home.exp.tab1.fullTitle",
            "home.exp.tab1.desc",
            "home.exp.tab1.highlight"
        ),
        new ExperienceDefinition(
            "dining",
            2,
            Set.of("sanctuary", "heritage"),
            "home.exp.tab2.tag",
            "home.exp.tab2.title",
            "home.exp.tab2.sub",
            "home.exp.tab2.kicker",
            "home.exp.tab2.fullTitle",
            "home.exp.tab2.desc",
            "home.exp.tab2.highlight"
        ),
        new ExperienceDefinition(
            "coastal",
            3,
            Set.of("sanctuary"),
            "home.exp.tab3.tag",
            "home.exp.tab3.title",
            "home.exp.tab3.sub",
            "home.exp.tab3.kicker",
            "home.exp.tab3.fullTitle",
            "home.exp.tab3.desc",
            "home.exp.tab3.highlight"
        ),
        new ExperienceDefinition(
            "earthlab",
            4,
            Set.of("sanctuary", "heritage"),
            "home.exp.tab4.tag",
            "home.exp.tab4.title",
            "home.exp.tab4.sub",
            "home.exp.tab4.kicker",
            "home.exp.tab4.fullTitle",
            "home.exp.tab4.desc",
            "home.exp.tab4.highlight"
        )
    );

    public List<ExperienceDefinition> getAllExperiences() {
        return DEFINITIONS;
    }

    public Optional<ExperienceDefinition> findByKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }
        String normalized = rawKey.trim().toLowerCase(Locale.ROOT);
        return DEFINITIONS.stream()
            .filter(def -> def.key().equals(normalized))
            .findFirst();
    }

    public boolean supportsBranch(String experienceKey, BranchSummaryDTO branch) {
        if (branch == null) {
            return false;
        }
        return supportsCollection(experienceKey, branch.getCollectionSlug());
    }

    public boolean supportsCollection(String experienceKey, String collectionSlug) {
        if (collectionSlug == null || collectionSlug.isBlank()) {
            return false;
        }
        String normalizedCollection = collectionSlug.trim().toLowerCase(Locale.ROOT);
        return findByKey(experienceKey)
            .map(def -> def.collectionSlugs().contains(normalizedCollection))
            .orElse(false);
    }

    public List<BranchSummaryDTO> filterBranches(String experienceKey, List<BranchSummaryDTO> branches) {
        if (branches == null || branches.isEmpty()) {
            return List.of();
        }
        if (findByKey(experienceKey).isEmpty()) {
            return branches;
        }
        return branches.stream()
            .filter(b -> supportsBranch(experienceKey, b))
            .toList();
    }

    public List<ExperienceDefinition> experiencesForCollection(String collectionSlug) {
        if (collectionSlug == null || collectionSlug.isBlank()) {
            return DEFINITIONS;
        }
        String normalized = collectionSlug.trim().toLowerCase(Locale.ROOT);
        return DEFINITIONS.stream()
            .filter(def -> def.collectionSlugs().contains(normalized))
            .toList();
    }

    public List<ParticipatingBranchLink> participatingBranchLinks(
        String experienceKey,
        List<BranchSummaryDTO> branches,
        boolean english
    ) {
        return filterBranches(experienceKey, branches).stream()
            .map(b -> ParticipatingBranchLink.builder()
                .id(b.getId())
                .branchName(i18nTextService.branchName(b.getBranchName(), english))
                .city(i18nTextService.city(b.getCity(), english))
                .url("/branches/" + b.getId() + "?experience=" + experienceKey + "#branch-experiences")
                .build())
            .toList();
    }

    public record ExperienceDefinition(
        String key,
        int order,
        Set<String> collectionSlugs,
        String tagKey,
        String titleKey,
        String subKey,
        String kickerKey,
        String fullTitleKey,
        String descKey,
        String highlightKey
    ) {
    }

    @Getter
    @Builder
    public static class ParticipatingBranchLink {
        private final Long id;
        private final String branchName;
        private final String city;
        private final String url;
    }
}
