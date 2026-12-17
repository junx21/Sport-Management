package com.sportivo.club.persistence;

import com.sportivo.club.domain.ParentLink;
import com.sportivo.club.domain.ParentLinkStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ParentLinkRepository extends JpaRepository<ParentLink, ParentLink.Id> {

    @Query("select count(l) from ParentLink l where l.id.playerId = :playerId and l.status <> :excluded")
    long countActiveForPlayer(Long playerId, ParentLinkStatus excluded);

    @Query("select l from ParentLink l where l.id.parentUserId = :parentUserId")
    List<ParentLink> findByParent(Long parentUserId);

    @Query("select l from ParentLink l where l.id.playerId in :playerIds and l.status = :status")
    List<ParentLink> findByPlayersAndStatus(Collection<Long> playerIds, ParentLinkStatus status);
}
