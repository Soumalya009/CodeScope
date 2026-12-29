package com.codescope.github;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConnectedRepositoryStore extends JpaRepository<ConnectedRepository, UUID> {
    List<ConnectedRepository> findByUserIdOrderByFullName(UUID userId);
    Optional<ConnectedRepository> findByIdAndUserId(UUID id, UUID userId);
    Optional<ConnectedRepository> findByUserIdAndGithubId(UUID userId, long githubId);
}
