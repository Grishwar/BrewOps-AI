
package com.brewops.backend.exception;

public class DuplicateBranchException extends RuntimeException {

    public DuplicateBranchException(String message) {
        super(message);
    }
}
