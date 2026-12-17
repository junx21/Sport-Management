package com.sportivo.callup.persistence;

import com.sportivo.callup.domain.CallUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CallUpRepository extends JpaRepository<CallUp, Long> {

    Optional<CallUp> findByEventId(Long eventId);
}
