package com.foodrush.identity.auth;

public class AccountDisabledException extends RuntimeException {

    public AccountDisabledException() {
        super("This account has been disabled");
    }
}
