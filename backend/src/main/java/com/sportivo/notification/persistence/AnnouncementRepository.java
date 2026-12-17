package com.sportivo.notification.persistence;

import com.sportivo.notification.domain.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findTop50ByTeamIdOrderByPinnedDescCreatedAtDesc(Long teamId);

    long countByTeamIdAndPinnedTrue(Long teamId);
}
