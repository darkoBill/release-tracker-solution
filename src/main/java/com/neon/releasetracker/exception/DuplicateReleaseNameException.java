package com.neon.releasetracker.exception;

public class DuplicateReleaseNameException extends RuntimeException {
    
    public DuplicateReleaseNameException(String name) {
        super(String.format("Release with name '%s' already exists", name));
    }
}