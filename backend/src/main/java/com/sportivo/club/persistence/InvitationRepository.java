package com.sportivo.club.persistence;

import com.sportivo.club.domain.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    List<Invitation> findByTeamIdAndUsedAtIsNullOrderByExpiresAtDesc(Long teamId);
}
