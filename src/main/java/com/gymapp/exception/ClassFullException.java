package com.gymapp.exception;

/**
 * Thrown when a member tries to book a class that has no free spots (Requirement #14).
 */
public class ClassFullException extends BusinessException {

    public ClassFullException() {
        super("Class is full. Join the waitlist?");
    }
}
