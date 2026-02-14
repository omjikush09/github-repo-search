package com.example.springgithub.controller;

import com.example.springgithub.dto.RepositoryDto;
import com.example.springgithub.dto.SearchRequest;
import com.example.springgithub.exception.GitHubApiException;
import com.example.springgithub.exception.GitHubRateLimitException;
import com.example.springgithub.service.GitHubRepositoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for GitHubController using MockMvc.
 */
@WebMvcTest(GitHubController.class)
class GitHubControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GitHubRepositoryService repositoryService;

    private RepositoryDto sampleRepo() {
        RepositoryDto dto = new RepositoryDto();
        dto.setId(123456L);
        dto.setName("spring-boot-example");
        dto.setDescription("An example repository for Spring Boot");
        dto.setOwner("user123");
        dto.setLanguage("Java");
        dto.setStars(450);
        dto.setForks(120);
        dto.setLastUpdated(Instant.parse("2024-01-01T12:00:00Z"));
        dto.setHtmlUrl("https://github.com/user123/spring-boot-example");
        dto.setOpenIssuesCount(5);
        dto.setWatchersCount(450);
        dto.setDefaultBranch("main");
        dto.setSize(2048L);
        return dto;
    }

    @Nested
    @DisplayName("POST /api/github/search")
    class SearchTests {

        @Test
        @DisplayName("should return repositories when search is successful")
        void searchSuccess() throws Exception {
            SearchRequest request = new SearchRequest("spring boot", "Java", "stars");
            when(repositoryService.searchAndSave(any(SearchRequest.class)))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message", is("Repositories fetched and saved successfully")))
                    .andExpect(jsonPath("$.repositories", hasSize(1)))
                    .andExpect(jsonPath("$.repositories[0].id", is(123456)))
                    .andExpect(jsonPath("$.repositories[0].name", is("spring-boot-example")))
                    .andExpect(jsonPath("$.repositories[0].owner", is("user123")))
                    .andExpect(jsonPath("$.repositories[0].language", is("Java")))
                    .andExpect(jsonPath("$.repositories[0].stars", is(450)))
                    .andExpect(jsonPath("$.repositories[0].forks", is(120)));
        }

        @Test
        @DisplayName("should return empty list message when no results found")
        void searchNoResults() throws Exception {
            SearchRequest request = new SearchRequest("nonexistent-repo-xyz", null, null);
            when(repositoryService.searchAndSave(any(SearchRequest.class)))
                    .thenReturn(List.of());

            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message", is("No repositories found for the given search criteria")))
                    .andExpect(jsonPath("$.repositories", hasSize(0)));
        }

        @Test
        @DisplayName("should return 400 when query is blank")
        void searchBlankQuery() throws Exception {
            SearchRequest request = new SearchRequest("", null, null);

            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", is("Validation Failed")))
                    .andExpect(jsonPath("$.details.query", notNullValue()));
        }

        @Test
        @DisplayName("should return 4xx when request body is missing")
        void searchMissingBody() throws Exception {
            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(""))
                    .andExpect(status().is4xxClientError());
        }

        @Test
        @DisplayName("should return 429 when GitHub rate limit is exceeded")
        void searchRateLimitExceeded() throws Exception {
            SearchRequest request = new SearchRequest("spring boot", null, null);
            when(repositoryService.searchAndSave(any(SearchRequest.class)))
                    .thenThrow(new GitHubRateLimitException("Rate limit exceeded"));

            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.error", is("Rate Limit Exceeded")));
        }

        @Test
        @DisplayName("should return 502 when GitHub API returns server error")
        void searchGitHubApiError() throws Exception {
            SearchRequest request = new SearchRequest("spring boot", null, null);
            when(repositoryService.searchAndSave(any(SearchRequest.class)))
                    .thenThrow(new GitHubApiException("GitHub API unavailable", 500));

            mockMvc.perform(post("/api/github/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.error", is("GitHub API Error")));
        }
    }

    @Nested
    @DisplayName("GET /api/github/repositories")
    class RetrieveTests {

        @Test
        @DisplayName("should return all repositories with no filters")
        void getAll() throws Exception {
            when(repositoryService.getRepositories(null, null, "stars"))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(get("/api/github/repositories"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(1)))
                    .andExpect(jsonPath("$.repositories[0].id", is(123456)));
        }

        @Test
        @DisplayName("should filter by language")
        void filterByLanguage() throws Exception {
            when(repositoryService.getRepositories(eq("Java"), eq(null), eq("stars")))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(get("/api/github/repositories")
                    .param("language", "Java"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(1)))
                    .andExpect(jsonPath("$.repositories[0].language", is("Java")));
        }

        @Test
        @DisplayName("should filter by minimum stars")
        void filterByMinStars() throws Exception {
            when(repositoryService.getRepositories(eq(null), eq(100), eq("stars")))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(get("/api/github/repositories")
                    .param("minStars", "100"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(1)));
        }

        @Test
        @DisplayName("should sort by forks")
        void sortByForks() throws Exception {
            when(repositoryService.getRepositories(eq(null), eq(null), eq("forks")))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(get("/api/github/repositories")
                    .param("sort", "forks"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(1)));
        }

        @Test
        @DisplayName("should return empty list when no matching repositories")
        void emptyResult() throws Exception {
            when(repositoryService.getRepositories(eq("Rust"), eq(null), eq("stars")))
                    .thenReturn(List.of());

            mockMvc.perform(get("/api/github/repositories")
                    .param("language", "Rust"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(0)));
        }

        @Test
        @DisplayName("should combine language and minStars filters")
        void combinedFilters() throws Exception {
            when(repositoryService.getRepositories(eq("Java"), eq(100), eq("updated")))
                    .thenReturn(List.of(sampleRepo()));

            mockMvc.perform(get("/api/github/repositories")
                    .param("language", "Java")
                    .param("minStars", "100")
                    .param("sort", "updated"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.repositories", hasSize(1)));
        }
    }
}
