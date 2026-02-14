package com.example.springgithub.controller;

import com.example.springgithub.dto.*;
import com.example.springgithub.service.GitHubRepositoryService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for GitHub repository search and retrieval operations.
 */
@RestController
@RequestMapping("/api/github")
public class GitHubController {

    private static final Logger log = LoggerFactory.getLogger(GitHubController.class);

    private final GitHubRepositoryService repositoryService;

    public GitHubController(GitHubRepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    /**
     * POST /api/github/search
     *
     * Search GitHub repositories, save results to database, and return them.
     *
     * @param request search criteria (query, language, sort)
     * @return search results with a success message
     */
    @PostMapping("/search")
    public ResponseEntity<SearchResponse> searchRepositories(
            @Valid @RequestBody SearchRequest request) {
        log.info("Search request received: query='{}', language='{}', sort='{}'",
                request.getQuery(), request.getLanguage(), request.getSort());

        List<RepositoryDto> repos = repositoryService.searchAndSave(request);

        String message = repos.isEmpty()
                ? "No repositories found for the given search criteria"
                : "Repositories fetched and saved successfully";

        return ResponseEntity.ok(new SearchResponse(message, repos));
    }

    /**
     * GET /api/github/repositories
     *
     * Retrieve stored repositories with optional filters.
     *
     * @param language optional programming language filter
     * @param minStars optional minimum stars filter
     * @param sort     optional sort field (stars, forks, updated)
     * @return filtered and sorted list of repositories
     */
    @GetMapping("/repositories")
    public ResponseEntity<RepositoryListResponse> getRepositories(
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Integer minStars,
            @RequestParam(required = false, defaultValue = "stars") String sort) {
        log.info("Retrieve request: language='{}', minStars={}, sort='{}'", language, minStars, sort);

        List<RepositoryDto> repos = repositoryService.getRepositories(language, minStars, sort);

        return ResponseEntity.ok(new RepositoryListResponse(repos));
    }
}
