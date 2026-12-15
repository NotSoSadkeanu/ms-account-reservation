package org.example.msaccountreservation.service;

import org.example.msaccountreservation.dto.*;
import org.example.msaccountreservation.exception.ClientAlreadyExistsException;
import org.example.msaccountreservation.exception.ClientHasActiveAccountsException;
import org.example.msaccountreservation.repository.AccountRepository;
import org.example.msaccountreservation.repository.ClientRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.example.msaccountreservation.entity.Client;
import org.example.msaccountreservation.entity.ClientStatus;
import org.example.msaccountreservation.exception.ClientNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import java.time.ZoneOffset;

@Service
public class ClientService {
    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;

    public ClientService(ClientRepository clientRepository, AccountRepository accountRepository) {
        this.clientRepository = clientRepository;
        this.accountRepository = accountRepository;
    }

    private void validateMdmIdIsUnique(Long mdmId) {
        if (clientRepository.existsByMdmId(mdmId)) {
            throw new ClientAlreadyExistsException();
        }
    }

    private Client toEntity(CreateClientRequest request) {
        Client client = Client.builder()
                .mdmId(request.getMdmId())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .middleName(request.getMiddleName())
                .citizenship(request.getCitizenship())
                .clientType(request.getClientType())
                .documentNumber(request.getDocumentNumber())
                .documentSeries(request.getDocumentSeries())
                .documentType(request.getDocumentType())
                .build();

        client.setStatus(ClientStatus.ACTIVE);
        return client;
    }

    public ClientResponse create(CreateClientRequest request) {
        validateMdmIdIsUnique(request.getMdmId());
        Client client = toEntity(request);
        Client savedClient = clientRepository.save(client);
        return toResponse(savedClient);
    }

    private ClientResponse toResponse(Client client) {
        ClientResponse clientResponse = new ClientResponse(
                client.getId(),
                client.getMdmId(),
                ClientResponse.StatusEnum.valueOf(client.getStatus().name()),
                client.getCreatedAt().atOffset(ZoneOffset.UTC),
                client.getUpdatedAt().atOffset(ZoneOffset.UTC)

        );
        clientResponse.setFirstName(client.getFirstName());
        clientResponse.setLastName(client.getLastName());
        clientResponse.setMiddleName(client.getMiddleName());
        clientResponse.setCitizenship(client.getCitizenship());
        clientResponse.setClientType(client.getClientType());
        clientResponse.setDocumentNumber(client.getDocumentNumber());
        clientResponse.setDocumentSeries(client.getDocumentSeries());
        clientResponse.setDocumentType(client.getDocumentType());
        return clientResponse;
    }

    public ClientInfoResponse findClient(UUID clientId) {
        Optional<Client> result = clientRepository.findById(clientId);

        Client client = result.orElseThrow(
                () -> new ClientNotFoundException(clientId)
        );

        return toClientInfoResponse(client);
    }

    public ClientPageResponse getClients(Integer page, Integer size, String lastName, Long mdmId) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clients = clientRepository.findByFilters(
                lastName, mdmId, pageable
        );
        List<ClientListItemResponse> content = clients.getContent()
                .stream()
                .map(this::toListItemResponse)
                .toList();
        return new ClientPageResponse(
                content,
                clients.getNumber(),
                clients.getSize(),
                clients.getTotalElements(),
                clients.getTotalPages());
    }

    public ClientResponse updateClient(UUID clientId, UpdateClientRequest request) {
        Optional<Client> result = clientRepository.findById(clientId);
        Client client = result.orElseThrow(
                () -> new ClientNotFoundException(clientId)
        );
        client.setFirstName(request.getFirstName());
        client.setLastName(request.getLastName());
        client.setMiddleName(request.getMiddleName());
        Client savedClient = clientRepository.save(client);
        return toResponse(savedClient);
    }

    private void validateNoActiveAccounts(UUID clientId) {
        if (accountRepository.existsByClient_IdAndStatus_NameIn(clientId, List.of("CREATED", "IN_CREATION"))) {
            throw new ClientHasActiveAccountsException(clientId);
        }
    }

    @Transactional
    public void deleteClient(UUID clientId) {
        Optional<Client> result = clientRepository.findById(clientId);
        Client client = result.orElseThrow(
                () -> new ClientNotFoundException(clientId)
        );
        validateNoActiveAccounts(clientId);
        client.setStatus(ClientStatus.DELETED);
    }

    public ClientExistsResponse checkClientExists(UUID clientId) {
        Optional<Client> result = clientRepository.findById(clientId);
        if (result.isEmpty()) {
            return new ClientExistsResponse(false, null);
        }
        Client client = result.orElseThrow();
        return new ClientExistsResponse(true, ClientExistsResponse.StatusEnum.valueOf(client.getStatus().name()));
    }

    private ClientInfoResponse toClientInfoResponse(Client client) {
        ClientResponse response = toResponse(client);
        ClientInfoResponse clientInfoResponse = new ClientInfoResponse(
                response.getId(),
                response.getMdmId(),
                ClientInfoResponse.StatusEnum.valueOf(response.getStatus().name()),
                response.getCreatedAt(),
                response.getUpdatedAt(),
                false
        );
        clientInfoResponse.setFirstName(response.getFirstName());
        clientInfoResponse.setLastName(response.getLastName());
        clientInfoResponse.setMiddleName(response.getMiddleName());
        clientInfoResponse.setCitizenship(response.getCitizenship());
        clientInfoResponse.setClientType(response.getClientType());
        clientInfoResponse.setDocumentNumber(response.getDocumentNumber());
        clientInfoResponse.setDocumentSeries(response.getDocumentSeries());
        clientInfoResponse.setDocumentType(response.getDocumentType());
        return clientInfoResponse;
    }

    private ClientListItemResponse toListItemResponse(Client client) {
        ClientListItemResponse response = new ClientListItemResponse(
                client.getId(),
                client.getMdmId(),
                ClientListItemResponse.StatusEnum.valueOf(client.getStatus().name())
        );

        response.setFirstName(client.getFirstName());
        response.setLastName(client.getLastName());
        response.setMiddleName(client.getMiddleName());

        return response;
    }

}