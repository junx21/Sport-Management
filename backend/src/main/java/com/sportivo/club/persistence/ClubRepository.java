package com.sportivo.club.persistence;

import com.sportivo.club.domain.Club;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ClubRepository extends JpaRepository<Club, Long> {

    @Query("select count(c) > 0 from Club c where lower(c.name) = lower(:name) and lower(c.city) = lower(:city)")
    boolean existsByNameAndCity(String name, String city);

    List<Club> findByManagerIdOrderByName(Long managerId);
}
