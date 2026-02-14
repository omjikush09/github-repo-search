package com.example.springgithub.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * JPA entity representing a GitHub repository stored in the database.
 * Uses the GitHub repository ID as the primary key to enable upsert behavior.
 */
@Entity
@Table(name = "github_repositories", indexes = {
        @Index(name = "idx_language", columnList = "language"),
        @Index(name = "idx_stars", columnList = "stars"),
        @Index(name = "idx_forks", columnList = "forks"),
        @Index(name = "idx_last_updated", columnList = "lastUpdated")
})
public class GitHubRepository {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String owner;

    private String language;

    @Column(nullable = false)
    private Integer stars;

    @Column(nullable = false)
    private Integer forks;

    @Column(nullable = false)
    private Instant lastUpdated;

    @Column(nullable = false)
    private String htmlUrl;

    private Integer openIssuesCount;

    private Integer watchersCount;

    private String defaultBranch;

    private Long size;

    @Column(nullable = false, updatable = false)
    private Instant createdInDb = Instant.now();

    private Instant updatedInDb;

    @PrePersist
    protected void onCreate() {
        createdInDb = Instant.now();
        updatedInDb = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedInDb = Instant.now();
    }

    // Constructors
    public GitHubRepository() {
    }

    public GitHubRepository(Long id, String name, String description, String owner,
            String language, Integer stars, Integer forks, Instant lastUpdated,
            String htmlUrl, Integer openIssuesCount, Integer watchersCount,
            String defaultBranch, Long size) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.owner = owner;
        this.language = language;
        this.stars = stars;
        this.forks = forks;
        this.lastUpdated = lastUpdated;
        this.htmlUrl = htmlUrl;
        this.openIssuesCount = openIssuesCount;
        this.watchersCount = watchersCount;
        this.defaultBranch = defaultBranch;
        this.size = size;
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Integer getStars() {
        return stars;
    }

    public void setStars(Integer stars) {
        this.stars = stars;
    }

    public Integer getForks() {
        return forks;
    }

    public void setForks(Integer forks) {
        this.forks = forks;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public void setHtmlUrl(String htmlUrl) {
        this.htmlUrl = htmlUrl;
    }

    public Integer getOpenIssuesCount() {
        return openIssuesCount;
    }

    public void setOpenIssuesCount(Integer openIssuesCount) {
        this.openIssuesCount = openIssuesCount;
    }

    public Integer getWatchersCount() {
        return watchersCount;
    }

    public void setWatchersCount(Integer watchersCount) {
        this.watchersCount = watchersCount;
    }

    public String getDefaultBranch() {
        return defaultBranch;
    }

    public void setDefaultBranch(String defaultBranch) {
        this.defaultBranch = defaultBranch;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public Instant getCreatedInDb() {
        return createdInDb;
    }

    public void setCreatedInDb(Instant createdInDb) {
        this.createdInDb = createdInDb;
    }

    public Instant getUpdatedInDb() {
        return updatedInDb;
    }

    public void setUpdatedInDb(Instant updatedInDb) {
        this.updatedInDb = updatedInDb;
    }
}
