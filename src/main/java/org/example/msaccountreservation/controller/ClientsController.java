package org.example.msaccountreservation.controller;

import org.example.msaccountreservation.api.ClientsApi;
import org.example.msaccountreservation.dto.*;
import org.example.msaccountreservation.service.ClientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class ClientsController implements ClientsApi {
    private final ClientService clientService;

    public ClientsController(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public ResponseEntity<ClientExistsResponse> checkClientExists(UUID clientId) {
        ClientExistsResponse clientExistsResponse = clientService.checkClientExists(clientId);
        return ResponseEntity.ok(clientExistsResponse);
    }

    @Override
    public ResponseEntity<ClientResponse> createClient(CreateClientRequest createClientRequest) {
        ClientResponse clientResponse = clientService.create(createClientRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(clientResponse);
    }

    @Override
    public ResponseEntity<Void> deleteClient(UUID clientId) {
        clientService.deleteClient(clientId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ClientInfoResponse> findClient(UUID clientId) {
        ClientInfoResponse clientResponse = clientService.findClient(clientId);
        return ResponseEntity.ok(clientResponse);
    }

    @Override
    public ResponseEntity<ClientPageResponse> getClients(Integer page, Integer size, String lastName, Long mdmId) {
        ClientPageResponse clientPageResponse = clientService.getClients(page, size, lastName, mdmId);
        return ResponseEntity.ok(clientPageResponse);
    }

    @Override
    public ResponseEntity<ClientResponse> updateClient(UUID clientId, UpdateClientRequest updateClientRequest) {
        ClientResponse clientResponse = clientService.updateClient(clientId, updateClientRequest);
        return ResponseEntity.ok(clientResponse);
    }
}