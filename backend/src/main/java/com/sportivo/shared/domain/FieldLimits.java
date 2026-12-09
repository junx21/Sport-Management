package com.sportivo.shared.domain;

/**
 * Maximum lengths of the text columns (Table 4.5). Entities (@Column) and DTOs (@Size)
 * use the same constants, so the API, the domain and the database cannot disagree (W4).
 * The values are also written in V1__init.sql; SchemaConstantsTest checks that they match.
 */
public final class FieldLimits {

    /** RFC 5321 maximum length of an e-mail address. */
    public static final int EMAIL = 254;
    public static final int NAME = 100;
    public static final int VENUE = 150;
    public static final int TITLE = 150;
    public static final int NOTE = 500;
    public static final int BODY = 2000;
    public static final int LINK = 255;
    /** Enum values stored as VARCHAR(20) with a CHECK constraint. */
    public static final int ENUM = 20;
    public static final int SHORT_ENUM = 10;
    public static final int HOME_AWAY = 4;
    public static final int CATEGORY = 30;
    public static final int NOTIFICATION_TYPE = 30;
    public static final int SEASON_LABEL = 20;
    public static final int FORMATION = 10;
    public static final int MAX_SHIRT_NUMBER = 99;

    private FieldLimits() {
    }
}
