package dev.quality.api.model;

/** Keep generated passwords out of diagnostic strings. */
public record CreateUser(String name, String email, String password) {
    @Override public String toString() { return "CreateUser[redacted]"; }
}
