package org.example.msaccountreservation.service;

import lombok.RequiredArgsConstructor;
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
import org.example.msaccountreservation.mapper.ClientMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientService {
    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;
    private final ClientMapper clientMapper;

    private void validateMdmIdIsUnique(Long mdmId) {
        if (clientRepository.existsByMdmId(mdmId)) {
            throw new ClientAlreadyExistsException();
        }
    }

    public ClientResponse create(CreateClientRequest request) {
        validateMdmIdIsUnique(request.getMdmId());
        Client client = clientMapper.toClient(request);
        Client savedClient = clientRepository.save(client);
        return clientMapper.toResponse(savedClient);
    }

    public ClientInfoResponse findClient(UUID clientId) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException(clientId));

        return clientMapper.toInfoResponse(client);
    }

    public ClientPageResponse getClients(Integer page, Integer size, String lastName, Long mdmId) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clients = clientRepository.findByFilters(
                lastName, mdmId, pageable
        );
        List<ClientListItemResponse> content = clients.getContent()
                .stream()
                .map(clientMapper::toListItemResponse)
                .toList();
        return new ClientPageResponse(
                content,
                clients.getNumber(),
                clients.getSize(),
                clients.getTotalElements(),
                clients.getTotalPages());
    }

    public ClientResponse updateClient(
            UUID clientId,
            UpdateClientRequest request
    ) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException(clientId));

        clientMapper.updateClient(request, client);

        Client savedClient = clientRepository.save(client);

        return clientMapper.toResponse(savedClient);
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

}