package com.petcare.domain.order;

public class InvalidStateTransitionException extends IllegalStateException {
    public InvalidStateTransitionException(String message) { super(message); }
}
