package org.example.msaccountreservation.exception;

public class ClientAlreadyExistsException extends RuntimeException {
    public ClientAlreadyExistsException() {
        super("Client with this mdmId already exists");
    }
}
