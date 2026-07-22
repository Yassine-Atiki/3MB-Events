package com.mbevents._mb_events.enums;

public enum RegistrationSource {
    /** Participant registered via the public event link (counts as a sold ticket). */
    PUBLIC,
    /** Organizer added the participant manually (invitation / guest list). */
    MANUAL,
    /** Organizer imported the participant from a spreadsheet. */
    IMPORT
}
