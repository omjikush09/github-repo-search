package com.example.springgithub.service;

import com.example.springgithub.dto.RepositoryDto;
import com.example.springgithub.dto.SearchRequest;
import com.example.springgithub.entity.GitHubRepository;
import com.example.springgithub.repository.GitHubRepositoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for GitHubRepositoryService.
 */
@ExtendWith(MockitoExtension.class)
class GitHubRepositoryServiceTest {

    @Mock
    private GitHubApiService gitHubApiService;

    @Mock
    private GitHubRepositoryRepository repository;

    @InjectMocks
    private GitHubRepositoryService service;

    private GitHubRepository sampleEntity() {
        GitHubRepository entity = new GitHubRepository();
        entity.setId(123456L);
        entity.setName("spring-boot-example");
        entity.setDescription("An example repository");
        entity.setOwner("user123");
        entity.setLanguage("Java");
        entity.setStars(450);
        entity.setForks(120);
        entity.setLastUpdated(Instant.parse("2024-01-01T12:00:00Z"));
        entity.setHtmlUrl("https://github.com/user123/spring-boot-example");
        entity.setOpenIssuesCount(5);
        entity.setWatchersCount(450);
        entity.setDefaultBranch("main");
        entity.setSize(2048L);
        return entity;
    }

    @Nested
    @DisplayName("searchAndSave")
    class SearchAndSaveTests {

        @Test
        @DisplayName("should fetch, save, and return repositories")
        void successfulSearchAndSave() {
            SearchRequest request = new SearchRequest("spring boot", "Java", "stars");
            GitHubRepository entity = sampleEntity();

            when(gitHubApiService.searchRepositories(request)).thenReturn(List.of(entity));
            when(repository.findById(entity.getId())).thenReturn(Optional.empty());
            when(repository.save(entity)).thenReturn(entity);

            List<RepositoryDto> result = service.searchAndSave(request);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getId()).isEqualTo(123456L);
            assertThat(result.get(0).getName()).isEqualTo("spring-boot-example");
            verify(repository, times(1)).save(entity);
        }

        @Test
        @DisplayName("should update existing repository instead of creating duplicate")
        void upsertExistingRepository() {
            SearchRequest request = new SearchRequest("spring boot", "Java", "stars");
            GitHubRepository incoming = sampleEntity();
            GitHubRepository existing = sampleEntity();
            existing.setStars(100); // old stars count

            when(gitHubApiService.searchRepositories(request)).thenReturn(List.of(incoming));
            when(repository.findById(incoming.getId())).thenReturn(Optional.of(existing));
            when(repository.save(existing)).thenReturn(existing);

            List<RepositoryDto> result = service.searchAndSave(request);

            assertThat(result).hasSize(1);
            // Verify the existing entity was updated with new stars count
            assertThat(existing.getStars()).isEqualTo(450);
            verify(repository, times(1)).save(existing);
        }

        @Test
        @DisplayName("should return empty list when no results from GitHub")
        void emptyResults() {
            SearchRequest request = new SearchRequest("nonexistent", null, null);
            when(gitHubApiService.searchRepositories(request)).thenReturn(List.of());

            List<RepositoryDto> result = service.searchAndSave(request);

            assertThat(result).isEmpty();
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getRepositories")
    class GetRepositoriesTests {

        @Test
        @DisplayName("should return all repositories with default sort")
        @SuppressWarnings("unchecked")
        void getAllWithDefaults() {
            GitHubRepository entity = sampleEntity();
            when(repository.findAll(any(Specification.class), any(Sort.class)))
                    .thenReturn(List.of(entity));

            List<RepositoryDto> result = service.getRepositories(null, null, null);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("spring-boot-example");
        }

        @Test
        @DisplayName("should pass language and minStars filters")
        @SuppressWarnings("unchecked")
        void withFilters() {
            when(repository.findAll(any(Specification.class), any(Sort.class)))
                    .thenReturn(List.of(sampleEntity()));

            List<RepositoryDto> result = service.getRepositories("Java", 100, "forks");

            assertThat(result).hasSize(1);
            verify(repository).findAll(any(Specification.class), any(Sort.class));
        }

        @Test
        @DisplayName("should return empty list when no matches")
        @SuppressWarnings("unchecked")
        void emptyResult() {
            when(repository.findAll(any(Specification.class), any(Sort.class)))
                    .thenReturn(List.of());

            List<RepositoryDto> result = service.getRepositories("Rust", null, "stars");

            assertThat(result).isEmpty();
        }
    }
}
