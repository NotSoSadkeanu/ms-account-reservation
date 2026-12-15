package org.example.msaccountreservation.exception;

import java.util.UUID;

public class ClientHasActiveAccountsException extends RuntimeException {

    public ClientHasActiveAccountsException(UUID clientId) {
        super("Client has active accounts: " + clientId);
    }
}