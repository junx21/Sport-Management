package com.sportivo.club.persistence;

import com.sportivo.club.domain.Season;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeasonRepository extends JpaRepository<Season, Long> {

    boolean existsByLabel(String label);

    List<Season> findAllByOrderByStartDateDesc();
}
