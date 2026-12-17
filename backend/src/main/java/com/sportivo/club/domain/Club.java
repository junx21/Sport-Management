package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "club")
public class Club extends BaseEntity {

    @Column(nullable = false, length = FieldLimits.NAME)
    private String name;

    @Column(nullable = false, length = FieldLimits.NAME)
    private String city;

    @Column(nullable = false, length = FieldLimits.ENUM)
    private String sport = "FOOTBALL";

    @Column(name = "manager_id", nullable = false)
    private Long managerId;

    protected Club() {
    }

    public Club(String name, String city, Long managerId) {
        this.name = name.trim();
        this.city = city.trim();
        this.managerId = managerId;
    }

    public String getName() { return name; }
    public String getCity() { return city; }
    public String getSport() { return sport; }
    public Long getManagerId() { return managerId; }
}
