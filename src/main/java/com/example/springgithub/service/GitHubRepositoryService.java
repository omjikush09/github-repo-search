package com.example.springgithub.service;

import com.example.springgithub.dto.RepositoryDto;
import com.example.springgithub.dto.SearchRequest;
import com.example.springgithub.entity.GitHubRepository;
import com.example.springgithub.repository.GitHubRepositoryRepository;
import com.example.springgithub.repository.GitHubRepositorySpecifications;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service handling business logic for searching, saving (upsert), and
 * retrieving repositories.
 */
@Service
public class GitHubRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(GitHubRepositoryService.class);

    private final GitHubApiService gitHubApiService;
    private final GitHubRepositoryRepository repository;

    public GitHubRepositoryService(GitHubApiService gitHubApiService,
            GitHubRepositoryRepository repository) {
        this.gitHubApiService = gitHubApiService;
        this.repository = repository;
    }

    /**
     * Search GitHub, save/update results in the database, and return DTOs.
     *
     * @param request the search criteria
     * @return list of RepositoryDto with the saved/updated data
     */
    @Transactional
    public List<RepositoryDto> searchAndSave(SearchRequest request) {
        List<GitHubRepository> fetchedRepos = gitHubApiService.searchRepositories(request);

        if (fetchedRepos.isEmpty()) {
            log.info("No results returned from GitHub API for query: {}", request.getQuery());
            return List.of();
        }

        // Upsert each repository
        List<GitHubRepository> savedRepos = fetchedRepos.stream()
                .map(this::upsertRepository)
                .collect(Collectors.toList());

        log.info("Saved/Updated {} repositories", savedRepos.size());

        return savedRepos.stream()
                .map(RepositoryDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Upsert a repository: if it exists by GitHub ID, update its fields; otherwise
     * insert a new record.
     */
    private GitHubRepository upsertRepository(GitHubRepository incoming) {
        Optional<GitHubRepository> existingOpt = repository.findById(incoming.getId());

        if (existingOpt.isPresent()) {
            GitHubRepository existing = existingOpt.get();
            existing.setName(incoming.getName());
            existing.setDescription(incoming.getDescription());
            existing.setOwner(incoming.getOwner());
            existing.setLanguage(incoming.getLanguage());
            existing.setStars(incoming.getStars());
            existing.setForks(incoming.getForks());
            existing.setLastUpdated(incoming.getLastUpdated());
            existing.setHtmlUrl(incoming.getHtmlUrl());
            existing.setOpenIssuesCount(incoming.getOpenIssuesCount());
            existing.setWatchersCount(incoming.getWatchersCount());
            existing.setDefaultBranch(incoming.getDefaultBranch());
            existing.setSize(incoming.getSize());
            return repository.save(existing);
        } else {
            return repository.save(incoming);
        }
    }

    /**
     * Retrieve stored repositories with optional filtering and sorting.
     *
     * @param language optional filter by programming language
     * @param minStars optional filter by minimum stars
     * @param sort     sort field: "stars", "forks", or "updated" (default: stars)
     * @return list of RepositoryDto matching the criteria
     */
    @Transactional(readOnly = true)
    public List<RepositoryDto> getRepositories(String language, Integer minStars, String sort) {
        Specification<GitHubRepository> spec = Specification.where(null);

        if (language != null && !language.isBlank()) {
            spec = spec.and(GitHubRepositorySpecifications.hasLanguage(language));
        }
        if (minStars != null) {
            spec = spec.and(GitHubRepositorySpecifications.hasMinStars(minStars));
        }

        Sort sortOrder = resolveSort(sort);

        List<GitHubRepository> repos = repository.findAll(spec, sortOrder);

        return repos.stream()
                .map(RepositoryDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Resolve the sort parameter to a Spring Data Sort object.
     */
    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "stars");
        }
        return switch (sort.toLowerCase()) {
            case "forks" -> Sort.by(Sort.Direction.DESC, "forks");
            case "updated" -> Sort.by(Sort.Direction.DESC, "lastUpdated");
            default -> Sort.by(Sort.Direction.DESC, "stars");
        };
    }
}
