package com.codescope.github;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface GithubIntegrationRepository extends JpaRepository<GithubIntegration, UUID> {
}
