package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.Period;

/** Sporting profile of a player. Players under 14 have no login (user_id NULL, UC-04). */
@Entity
@Table(name = "player")
public class Player extends BaseEntity {

    public static final int MIN_AGE_OWN_LOGIN = 14;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "first_name", nullable = false, length = FieldLimits.NAME)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = FieldLimits.NAME)
    private String lastName;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    protected Player() {
    }

    public Player(Long userId, String firstName, String lastName, LocalDate birthDate) {
        this.userId = userId;
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
        this.birthDate = birthDate;
    }

    public static int ageOn(LocalDate birthDate, LocalDate today) {
        return Period.between(birthDate, today).getYears();
    }

    public boolean isUnder14(LocalDate today) {
        return ageOn(birthDate, today) < MIN_AGE_OWN_LOGIN;
    }

    /** The family corrects the name or the birth date of the player. */
    public void correct(String firstName, String lastName, LocalDate birthDate) {
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
        this.birthDate = birthDate;
    }

    /** Right to erasure (NFR-L1): keep the row, remove the personal data. */
    public void anonymise() {
        this.firstName = "Deleted";
        this.lastName = "player";
        this.birthDate = LocalDate.of(birthDate.getYear(), 1, 1);
        this.userId = null;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public Long getUserId() { return userId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public LocalDate getBirthDate() { return birthDate; }
}
