package com.example.springgithub.repository;

import com.example.springgithub.entity.GitHubRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for GitHubRepository entities.
 * JpaSpecificationExecutor enables dynamic query building via Specifications.
 */
@Repository
public interface GitHubRepositoryRepository extends JpaRepository<GitHubRepository, Long>,
        JpaSpecificationExecutor<GitHubRepository> {
}
