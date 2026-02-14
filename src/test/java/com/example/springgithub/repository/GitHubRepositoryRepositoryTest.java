package com.example.springgithub.repository;

import com.example.springgithub.entity.GitHubRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the repository layer using H2 in-memory database.
 */
@DataJpaTest
@ActiveProfiles("test")
class GitHubRepositoryRepositoryTest {

    @Autowired
    private GitHubRepositoryRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();

        GitHubRepository repo1 = new GitHubRepository(
                1L, "spring-boot", "Spring Boot framework", "pivotal",
                "Java", 60000, 40000, Instant.parse("2024-06-01T00:00:00Z"),
                "https://github.com/spring-projects/spring-boot",
                200, 60000, "main", 150000L);

        GitHubRepository repo2 = new GitHubRepository(
                2L, "react", "React library", "facebook",
                "JavaScript", 200000, 40000, Instant.parse("2024-07-01T00:00:00Z"),
                "https://github.com/facebook/react",
                500, 200000, "main", 250000L);

        GitHubRepository repo3 = new GitHubRepository(
                3L, "django", "Django framework", "django",
                "Python", 70000, 30000, Instant.parse("2024-05-01T00:00:00Z"),
                "https://github.com/django/django",
                100, 70000, "main", 100000L);

        repository.saveAll(List.of(repo1, repo2, repo3));
    }

    @Test
    @DisplayName("should save and retrieve repository by ID")
    void findById() {
        Optional<GitHubRepository> result = repository.findById(1L);
        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("spring-boot");
    }

    @Test
    @DisplayName("should filter by language using specification")
    void filterByLanguage() {
        Specification<GitHubRepository> spec = GitHubRepositorySpecifications.hasLanguage("Java");
        List<GitHubRepository> result = repository.findAll(spec);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("spring-boot");
    }

    @Test
    @DisplayName("should filter by language case-insensitively")
    void filterByLanguageCaseInsensitive() {
        Specification<GitHubRepository> spec = GitHubRepositorySpecifications.hasLanguage("java");
        List<GitHubRepository> result = repository.findAll(spec);

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("should filter by minimum stars")
    void filterByMinStars() {
        Specification<GitHubRepository> spec = GitHubRepositorySpecifications.hasMinStars(65000);
        List<GitHubRepository> result = repository.findAll(spec);

        assertThat(result).hasSize(2); // react (200000) and django (70000)
    }

    @Test
    @DisplayName("should combine language and minStars filters")
    void combinedFilters() {
        Specification<GitHubRepository> spec = Specification
                .where(GitHubRepositorySpecifications.hasLanguage("JavaScript"))
                .and(GitHubRepositorySpecifications.hasMinStars(100000));

        List<GitHubRepository> result = repository.findAll(spec);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("react");
    }

    @Test
    @DisplayName("should sort by stars descending")
    void sortByStars() {
        List<GitHubRepository> result = repository.findAll(
                Sort.by(Sort.Direction.DESC, "stars"));

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getName()).isEqualTo("react");
        assertThat(result.get(1).getName()).isEqualTo("django");
        assertThat(result.get(2).getName()).isEqualTo("spring-boot");
    }

    @Test
    @DisplayName("should sort by lastUpdated descending")
    void sortByLastUpdated() {
        List<GitHubRepository> result = repository.findAll(
                Sort.by(Sort.Direction.DESC, "lastUpdated"));

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getName()).isEqualTo("react"); // July
        assertThat(result.get(1).getName()).isEqualTo("spring-boot"); // June
        assertThat(result.get(2).getName()).isEqualTo("django"); // May
    }

    @Test
    @DisplayName("should upsert existing repository")
    void upsertRepository() {
        Optional<GitHubRepository> existing = repository.findById(1L);
        assertThat(existing).isPresent();
        assertThat(existing.get().getStars()).isEqualTo(60000);

        // Update stars
        existing.get().setStars(65000);
        repository.save(existing.get());

        Optional<GitHubRepository> updated = repository.findById(1L);
        assertThat(updated).isPresent();
        assertThat(updated.get().getStars()).isEqualTo(65000);

        // Ensure no duplicates
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("should return empty when no match for language")
    void noMatchForLanguage() {
        Specification<GitHubRepository> spec = GitHubRepositorySpecifications.hasLanguage("Rust");
        List<GitHubRepository> result = repository.findAll(spec);

        assertThat(result).isEmpty();
    }
}
