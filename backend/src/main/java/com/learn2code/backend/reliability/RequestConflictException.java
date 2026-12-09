package com.learn2code.backend.reliability;
public class RequestConflictException extends RuntimeException {
    public RequestConflictException() { super("This request ID was already used with different content."); }
}
