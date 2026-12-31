package com.tgle.planner;

public final class ApiPaths {

    public static final String BASE = "/api/v1";
    public static final String ACCOUNT = BASE + "/me";
    public static final String AUTH = BASE + "/auth";
    public static final String EVENTS = BASE + "/events";
    public static final String INVITATIONS = "/invitations";
    public static final String NOTIFICATIONS = ACCOUNT + "/notifications";
    public static final String PARTICIPANTS = "/participants";
    public static final String STREAM = NOTIFICATIONS + "/stream";
    public static final String TICKET_TYPES = "/ticket-types";
    public static final String USERS = BASE + "/users";
    public static final String MY_EVENTS = ACCOUNT + "/events";
    public static final String MY_BOOKMARKS = ACCOUNT + "/bookmarks";
    public static final String MY_INVITATIONS = ACCOUNT + INVITATIONS;
    public static final String MY_PARTICIPATION = ACCOUNT + "/participation";

    private ApiPaths() {}
}
