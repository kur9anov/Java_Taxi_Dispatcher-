package com.taxi.dispatcher.exception;

public class DataAccessException extends DispatcherException {
    private final boolean conflict;

    public DataAccessException(String message) {
        super(message);
        this.conflict = false;
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
        this.conflict = false;
    }

    public DataAccessException(String message, Throwable cause, boolean conflict) {
        super(message, cause);
        this.conflict = conflict;
    }

    public boolean isConflict() {
        return conflict;
    }
}
