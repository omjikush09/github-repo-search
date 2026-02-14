package com.example.springgithub.service;

import com.example.springgithub.dto.RepositoryDto;
import com.example.springgithub.dto.SearchRequest;
import com.example.springgithub.entity.GitHubRepository;
import com.example.springgithub.exception.GitHubApiException;
import com.example.springgithub.exception.GitHubRateLimitException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Service responsible for calling the GitHub Search Repositories API,
 * parsing the response, and returning domain objects.
 */
@Service
public class GitHubApiService {

    private static final Logger log = LoggerFactory.getLogger(GitHubApiService.class);
    private static final int MAX_PER_PAGE = 30;

    private final WebClient gitHubWebClient;

    public GitHubApiService(WebClient gitHubWebClient) {
        this.gitHubWebClient = gitHubWebClient;
    }

    /**
     * Search GitHub repositories based on the given criteria.
     *
     * @param request the search request containing query, language, and sort
     * @return list of GitHubRepository entities parsed from the API response
     */
    public List<GitHubRepository> searchRepositories(SearchRequest request) {
        String q = buildQueryString(request);
        String sort = resolveSort(request.getSort());

        log.info("Searching GitHub API with q='{}', sort='{}'", q, sort);

        JsonNode responseBody = gitHubWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search/repositories")
                        .queryParam("q", q)
                        .queryParam("sort", sort)
                        .queryParam("order", "desc")
                        .queryParam("per_page", MAX_PER_PAGE)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                    if (clientResponse.statusCode().value() == 403) {
                        return Mono.error(new GitHubRateLimitException(
                                "GitHub API rate limit exceeded. Please try again later or configure a personal access token."));
                    }
                    if (clientResponse.statusCode().value() == 422) {
                        return Mono.error(new GitHubApiException(
                                "Invalid search query. Please check your search parameters.", 422));
                    }
                    return Mono.error(new GitHubApiException(
                            "GitHub API client error: " + clientResponse.statusCode(),
                            clientResponse.statusCode().value()));
                })
                .onStatus(HttpStatusCode::is5xxServerError, clientResponse -> Mono.error(new GitHubApiException(
                        "GitHub API is currently unavailable. Please try again later.",
                        clientResponse.statusCode().value())))
                .bodyToMono(JsonNode.class)
                .block();

        if (responseBody == null || !responseBody.has("items")) {
            log.warn("GitHub API returned null or missing 'items' field");
            return List.of();
        }

        return parseItems(responseBody.get("items"));
    }

    /**
     * Build the GitHub search query string.
     * If a language is specified, it is appended as a qualifier.
     */
    private String buildQueryString(SearchRequest request) {
        StringBuilder q = new StringBuilder(request.getQuery());
        if (request.getLanguage() != null && !request.getLanguage().isBlank()) {
            q.append(" language:").append(request.getLanguage());
        }
        return q.toString();
    }

    /**
     * Resolve the sort parameter to a valid GitHub API sort value.
     */
    private String resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "stars";
        }
        return switch (sort.toLowerCase()) {
            case "stars" -> "stars";
            case "forks" -> "forks";
            case "updated" -> "updated";
            default -> "stars";
        };
    }

    /**
     * Parse the 'items' array from the GitHub API response into entities.
     */
    private List<GitHubRepository> parseItems(JsonNode items) {
        List<GitHubRepository> repositories = new ArrayList<>();

        for (JsonNode item : items) {
            try {
                GitHubRepository repo = new GitHubRepository();
                repo.setId(item.get("id").asLong());
                repo.setName(getTextOrNull(item, "name"));
                repo.setDescription(getTextOrNull(item, "description"));
                repo.setOwner(item.has("owner") && item.get("owner").has("login")
                        ? item.get("owner").get("login").asText()
                        : "unknown");
                repo.setLanguage(getTextOrNull(item, "language"));
                repo.setStars(item.has("stargazers_count") ? item.get("stargazers_count").asInt() : 0);
                repo.setForks(item.has("forks_count") ? item.get("forks_count").asInt() : 0);
                repo.setLastUpdated(item.has("updated_at")
                        ? Instant.parse(item.get("updated_at").asText())
                        : Instant.now());
                repo.setHtmlUrl(getTextOrNull(item, "html_url"));
                repo.setOpenIssuesCount(item.has("open_issues_count") ? item.get("open_issues_count").asInt() : 0);
                repo.setWatchersCount(item.has("watchers_count") ? item.get("watchers_count").asInt() : 0);
                repo.setDefaultBranch(getTextOrNull(item, "default_branch"));
                repo.setSize(item.has("size") ? item.get("size").asLong() : 0L);

                repositories.add(repo);
            } catch (Exception e) {
                log.warn("Failed to parse repository item: {}", e.getMessage());
                // Skip malformed items but continue processing
            }
        }

        log.info("Parsed {} repositories from GitHub API response", repositories.size());
        return repositories;
    }

    private String getTextOrNull(JsonNode node, String field) {
        if (node.has(field) && !node.get(field).isNull()) {
            return node.get(field).asText();
        }
        return null;
    }
}
