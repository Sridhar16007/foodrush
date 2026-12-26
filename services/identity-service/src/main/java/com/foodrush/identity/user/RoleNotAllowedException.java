package com.foodrush.identity.user;

public class RoleNotAllowedException extends RuntimeException {

    public RoleNotAllowedException(Role role) {
        super("Role " + role + " cannot be selected during registration");
    }
}
