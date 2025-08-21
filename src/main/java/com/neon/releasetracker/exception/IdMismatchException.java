package com.neon.releasetracker.exception;

import java.util.UUID;

public class IdMismatchException extends RuntimeException {
    
    public IdMismatchException(UUID pathId, UUID bodyId) {
        super(String.format("Path ID '%s' does not match body ID '%s'", pathId, bodyId));
    }
}