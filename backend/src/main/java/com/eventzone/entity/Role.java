package com.eventzone.entity;

/** Allowed values of {@link User#getRole()}. The role is stored as a plain String, as the spec asks. */
public final class Role {

    public static final String ATTENDEE = "ATTENDEE";
    public static final String ORGANISER = "ORGANISER";
    public static final String ADMIN = "ADMIN";

    private Role() {
    }
}
