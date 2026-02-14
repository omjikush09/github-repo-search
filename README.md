# GitHub Repository Searcher

A Spring Boot application that allows users to search for GitHub repositories using the GitHub REST API, stores search results in a PostgreSQL database, and provides an API endpoint to retrieve stored results based on filter criteria.

## Tech Stack

- **Java 17** + **Spring Boot 3.4.2**
- **Spring Data JPA** (Hibernate)
- **PostgreSQL 16** (production) / **H2** (tests)
- **Spring WebFlux WebClient** (for calling GitHub API)
- **JUnit 5 + Mockito + AssertJ** (testing)
- **Gradle** (build tool)

## Architecture

```
com.example.springgithub
├── config/              # WebClient configuration
├── controller/          # REST controllers
├── dto/                 # Request/Response DTOs
├── entity/              # JPA entities
├── exception/           # Custom exceptions + global handler
├── repository/          # Spring Data JPA repositories + specifications
└── service/             # Business logic
```

**Design Patterns Used:**

- **Repository Pattern** – Spring Data JPA repositories for data access
- **Specification Pattern** – Dynamic query building with JPA Specifications
- **DTO Pattern** – Separate DTOs for API request/response, decoupled from entities
- **Global Exception Handler** – `@RestControllerAdvice` for uniform error responses

## Prerequisites

- Java 17+
- Docker & Docker Compose (for PostgreSQL)
- Gradle (or use the included Gradle wrapper)

## Quick Start

### 1. Start PostgreSQL

```bash
docker-compose up -d
```

This starts a PostgreSQL 16 instance with:

- **Database:** `github_repos`
- **Username:** `postgres`
- **Password:** `postgres`
- **Port:** `5432`

### 2. Run the Application

```bash
./gradlew bootRun
```

The application starts on `http://localhost:8080`.

### 3. Run Tests

```bash
./gradlew test
```

Tests use an H2 in-memory database, so PostgreSQL is not required for testing.

## Configuration

### Application Properties

| Property                     | Default                                         | Description                                                     |
| ---------------------------- | ----------------------------------------------- | --------------------------------------------------------------- |
| `spring.datasource.url`      | `jdbc:postgresql://localhost:5432/github_repos` | PostgreSQL connection URL                                       |
| `spring.datasource.username` | `postgres`                                      | Database username                                               |
| `spring.datasource.password` | `postgres`                                      | Database password                                               |
| `github.api.base-url`        | `https://api.github.com`                        | GitHub API base URL                                             |
| `github.api.token`           | _(empty)_                                       | GitHub Personal Access Token (optional, for higher rate limits) |

### GitHub API Rate Limits

- **Without token:** 10 requests/minute for search API
- **With token:** 30 requests/minute for search API

To set a token, update `application.properties`:

```properties
github.api.token=ghp_your_personal_access_token_here
```

## API Documentation

### 1. Search GitHub Repositories

**Endpoint:** `POST /api/github/search`

Searches GitHub for repositories matching the criteria, saves/updates the results in the database, and returns them.

**Request Body:**

```json
{
	"query": "spring boot",
	"language": "Java",
	"sort": "stars"
}
```

| Field      | Type   | Required | Description                                                |
| ---------- | ------ | -------- | ---------------------------------------------------------- |
| `query`    | string | ✅       | Search query (partial or full repository name)             |
| `language` | string | ❌       | Filter by programming language                             |
| `sort`     | string | ❌       | Sort by: `stars`, `forks`, or `updated` (default: `stars`) |

**Response (200 OK):**

```json
{
	"message": "Repositories fetched and saved successfully",
	"repositories": [
		{
			"id": 123456,
			"name": "spring-boot-example",
			"description": "An example repository for Spring Boot",
			"owner": "user123",
			"language": "Java",
			"stars": 450,
			"forks": 120,
			"lastUpdated": "2024-01-01T12:00:00Z",
			"htmlUrl": "https://github.com/user123/spring-boot-example",
			"openIssuesCount": 5,
			"watchersCount": 450,
			"defaultBranch": "main",
			"size": 2048
		}
	]
}
```

**Error Responses:**

| Status | When                           |
| ------ | ------------------------------ |
| `400`  | Query is blank or missing      |
| `429`  | GitHub API rate limit exceeded |
| `502`  | GitHub API returned an error   |

---

### 2. Retrieve Stored Repositories

**Endpoint:** `GET /api/github/repositories`

Retrieves previously stored repositories with optional filtering and sorting.

**Query Parameters:**

| Parameter  | Type    | Required | Description                                                |
| ---------- | ------- | -------- | ---------------------------------------------------------- |
| `language` | string  | ❌       | Filter by programming language                             |
| `minStars` | integer | ❌       | Minimum stars count                                        |
| `sort`     | string  | ❌       | Sort by: `stars`, `forks`, or `updated` (default: `stars`) |

**Example Requests:**

```
GET /api/github/repositories
GET /api/github/repositories?language=Java
GET /api/github/repositories?language=Java&minStars=100&sort=stars
GET /api/github/repositories?minStars=1000&sort=forks
```

**Response (200 OK):**

```json
{
	"repositories": [
		{
			"id": 123456,
			"name": "spring-boot-example",
			"description": "An example repository for Spring Boot",
			"owner": "user123",
			"language": "Java",
			"stars": 450,
			"forks": 120,
			"lastUpdated": "2024-01-01T12:00:00Z",
			"htmlUrl": "https://github.com/user123/spring-boot-example",
			"openIssuesCount": 5,
			"watchersCount": 450,
			"defaultBranch": "main",
			"size": 2048
		}
	]
}
```

---

### Error Response Format

All errors return a consistent JSON structure:

```json
{
	"status": 429,
	"error": "Rate Limit Exceeded",
	"message": "GitHub API rate limit exceeded. Please try again later or configure a personal access token.",
	"timestamp": "2024-01-15T10:30:00Z"
}
```

## Database Schema

The `github_repositories` table stores the following fields:

| Column              | Type          | Description                                |
| ------------------- | ------------- | ------------------------------------------ |
| `id`                | BIGINT (PK)   | GitHub repository ID (unique, from GitHub) |
| `name`              | VARCHAR       | Repository name                            |
| `description`       | VARCHAR(2000) | Repository description                     |
| `owner`             | VARCHAR       | Repository owner login                     |
| `language`          | VARCHAR       | Primary programming language               |
| `stars`             | INTEGER       | Stargazers count                           |
| `forks`             | INTEGER       | Forks count                                |
| `last_updated`      | TIMESTAMP     | Last updated date on GitHub                |
| `html_url`          | VARCHAR       | URL to the repository                      |
| `open_issues_count` | INTEGER       | Number of open issues                      |
| `watchers_count`    | INTEGER       | Number of watchers                         |
| `default_branch`    | VARCHAR       | Default branch name                        |
| `size`              | BIGINT        | Repository size in KB                      |
| `created_in_db`     | TIMESTAMP     | When the record was first created          |
| `updated_in_db`     | TIMESTAMP     | When the record was last updated           |

**Indexes:** `language`, `stars`, `forks`, `last_updated`

## Testing with Postman

### Import these requests into Postman:

1. **Search for Java repos:**
   - Method: `POST`
   - URL: `http://localhost:8080/api/github/search`
   - Body (JSON):
     ```json
     { "query": "spring boot", "language": "Java", "sort": "stars" }
     ```

2. **Search for Python repos:**
   - Method: `POST`
   - URL: `http://localhost:8080/api/github/search`
   - Body (JSON):
     ```json
     { "query": "django", "language": "Python", "sort": "forks" }
     ```

3. **Get all stored repositories:**
   - Method: `GET`
   - URL: `http://localhost:8080/api/github/repositories`

4. **Get Java repos with 100+ stars:**
   - Method: `GET`
   - URL: `http://localhost:8080/api/github/repositories?language=Java&minStars=100&sort=stars`

## Test Coverage

The project includes comprehensive tests:

- **Controller tests** (`GitHubControllerTest`) – 11 tests covering API endpoints, validation, error handling
- **Service tests** (`GitHubRepositoryServiceTest`) – 6 tests covering business logic, upsert behavior
- **Repository tests** (`GitHubRepositoryRepositoryTest`) – 8 tests covering data access, filtering, sorting
- **Context load test** – Verifies Spring context initialization
