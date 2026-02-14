package com.example.springgithub.dto;

import java.util.List;

/**
 * Response DTO for the retrieve stored repositories endpoint.
 */
public class RepositoryListResponse {

    private List<RepositoryDto> repositories;

    public RepositoryListResponse() {
    }

    public RepositoryListResponse(List<RepositoryDto> repositories) {
        this.repositories = repositories;
    }

    public List<RepositoryDto> getRepositories() {
        return repositories;
    }

    public void setRepositories(List<RepositoryDto> repositories) {
        this.repositories = repositories;
    }
}
