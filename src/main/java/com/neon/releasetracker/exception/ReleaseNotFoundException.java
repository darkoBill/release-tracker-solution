package com.neon.releasetracker.exception;

import java.util.UUID;

public class ReleaseNotFoundException extends RuntimeException {
    
    public ReleaseNotFoundException(UUID id) {
        super(String.format("Release with id '%s' not found", id));
    }
}