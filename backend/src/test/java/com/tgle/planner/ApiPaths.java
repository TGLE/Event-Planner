package com.tgle.planner;

public final class ApiPaths {

    public static final String BASE = "/api/v1";
    public static final String ACCOUNT = BASE + "/me";
    public static final String AUTH = BASE + "/auth";
    public static final String CHECK_INS = "/check-ins";
    public static final String EVENTS = BASE + "/events";
    public static final String INVITATIONS = "/invitations";
    public static final String PARTICIPANTS = "/participants";
    public static final String TICKET_TYPES = "/ticket-types";
    public static final String USERS = BASE + "/users";
    public static final String MY_INVITATIONS = ACCOUNT + INVITATIONS;

    private ApiPaths() {}
}
