package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A team belongs to exactly one club and one season (UC-02). */
@Entity
@Table(name = "team")
public class Team extends BaseEntity {

    @Column(name = "club_id", nullable = false)
    private Long clubId;

    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    @Column(nullable = false, length = FieldLimits.NAME)
    private String name;

    @Column(nullable = false, length = FieldLimits.CATEGORY)
    private String category;

    protected Team() {
    }

    public Team(Long clubId, Long seasonId, String name, String category) {
        this.clubId = clubId;
        this.seasonId = seasonId;
        this.name = name.trim();
        this.category = category.trim();
    }

    public Long getClubId() { return clubId; }
    public Long getSeasonId() { return seasonId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
}
