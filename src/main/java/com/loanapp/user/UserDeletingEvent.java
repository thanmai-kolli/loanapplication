package com.loanapp.user;

/**
 * Published by the user module just before a user is deleted, inside the same transaction.
 * Any module may listen with @EventListener and throw an exception to stop the delete.
 * This lets the loan module protect its data without the user module depending on it.
 */
public record UserDeletingEvent(long userId) {
}
