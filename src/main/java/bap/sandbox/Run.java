package bap.sandbox;

/** What one run of a player's code gave: what it printed, what went wrong, and how it ended. */
public record Run(String output, String errors, int exitCode) {}
