package com.inventory.exception;

public class CrossTenantAccessException extends RuntimeException {
    public CrossTenantAccessException() {
        super("Access to a resource outside your tenant is not allowed.");
    }
}