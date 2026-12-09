package com.sportivo.notification.persistence;

import com.sportivo.notification.domain.DeliveryFailure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface DeliveryFailureRepository extends JpaRepository<DeliveryFailure, Long> {

    long countByChannelAndFailedAtAfter(String channel, Instant since);
}
