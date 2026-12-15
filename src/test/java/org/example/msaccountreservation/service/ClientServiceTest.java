package org.example.msaccountreservation.service;

import org.example.msaccountreservation.dto.*;
import org.example.msaccountreservation.entity.Client;
import org.example.msaccountreservation.entity.ClientStatus;
import org.example.msaccountreservation.exception.ClientAlreadyExistsException;
import org.example.msaccountreservation.exception.ClientNotFoundException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;

import org.example.msaccountreservation.exception.ClientHasActiveAccountsException;
import org.example.msaccountreservation.repository.ClientRepository;
import org.example.msaccountreservation.repository.AccountRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private ClientService clientService;

    @Test
    void deleteClient_whenClientExistsAndHasNoActiveAccounts_setsStatusToDeleted() {
        UUID clientId = UUID.randomUUID();
        Client client = Client.builder().build();
        client.setStatus(ClientStatus.ACTIVE);
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(accountRepository.existsByClient_IdAndStatus_NameIn(clientId, List.of("CREATED", "IN_CREATION"))).thenReturn(false);
        clientService.deleteClient(clientId);
        assertEquals(ClientStatus.DELETED, client.getStatus());
    }

    @Test
    void deleteClient_whenClientExistsAndHasActiveAccounts_throwsException() {
        UUID clientId = UUID.randomUUID();
        Client client = Client.builder().build();
        client.setStatus(ClientStatus.ACTIVE);
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(accountRepository.existsByClient_IdAndStatus_NameIn(clientId, List.of("CREATED", "IN_CREATION"))).thenReturn(true);
        assertThrows(ClientHasActiveAccountsException.class, () -> {
            clientService.deleteClient(clientId);
        });
        assertEquals(ClientStatus.ACTIVE, client.getStatus());
    }

    @Test
    void deleteClient_whenClientNotFound_throwsException() {
        UUID clientId = UUID.randomUUID();
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());
        assertThrows(ClientNotFoundException.class, () -> {
            clientService.deleteClient(clientId);
        });
    }

    @Test
    void checkClientExists_whenClientNotFound_returnsFalse() {
        UUID clientId = UUID.randomUUID();
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());
        ClientExistsResponse response = clientService.checkClientExists(clientId);
        assertFalse(response.getExists());
        assertNull(response.getStatus());
    }

    @Test
    void checkClientExists_whenClientFound_returnsTrueAndStatus() {
        UUID clientId = UUID.randomUUID();
        Client client = Client.builder().build();
        client.setStatus(ClientStatus.ACTIVE);
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        ClientExistsResponse response = clientService.checkClientExists(clientId);
        assertTrue(response.getExists());
        assertEquals(ClientExistsResponse.StatusEnum.ACTIVE, response.getStatus());
    }

    @Test
    void findClient_whenClientNotFound_throwsException() {
        UUID clientId = UUID.randomUUID();
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());
        assertThrows(ClientNotFoundException.class, () -> {
            clientService.findClient(clientId);
        });
    }

    @Test
    void findClient_whenClientFound_returnsClientResponse() {
        UUID clientId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2010-10-10T10:00:00Z");
        Instant updatedAt = Instant.parse("2010-10-10T11:00:00Z");
        Client client = Client.builder().firstName("Andrey").lastName("Petrov").mdmId(12345L).build();
        client.setId(clientId);
        client.setStatus(ClientStatus.ACTIVE);
        client.setCreatedAt(createdAt);
        client.setUpdatedAt(updatedAt);
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        ClientInfoResponse response = clientService.findClient(clientId);
        assertNotNull(response);
        assertEquals(clientId, response.getId());
        assertEquals("Andrey", response.getFirstName());
        assertEquals("Petrov", response.getLastName());
        assertEquals(12345L, response.getMdmId());
        assertEquals(ClientInfoResponse.StatusEnum.ACTIVE, response.getStatus());
        assertEquals(createdAt.atOffset(ZoneOffset.UTC), response.getCreatedAt());
        assertEquals(updatedAt.atOffset(ZoneOffset.UTC), response.getUpdatedAt());
        assertFalse(response.getHasAccounts());
    }

    @Test
    void create_whenClientAlreadyExists_throwsException() {
        CreateClientRequest request = new CreateClientRequest(12345L);
        when(clientRepository.existsByMdmId(request.getMdmId())).thenReturn(true);
        assertThrows(ClientAlreadyExistsException.class, () -> clientService.create(request));
    }

    @Test
    void create_whenClientDoesNotExist_savesClient() {
        CreateClientRequest request = new CreateClientRequest(12345L).firstName("Ivan").lastName("Ivanov");
        when(clientRepository.existsByMdmId(request.getMdmId())).thenReturn(false);
        Client savedClient = Client.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .mdmId(request.getMdmId())
                .build();
        savedClient.setId(UUID.randomUUID());
        savedClient.setStatus(ClientStatus.ACTIVE);
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        savedClient.setCreatedAt(now);
        savedClient.setUpdatedAt(now);
        when(clientRepository.save(any(Client.class))).thenReturn(savedClient);
        ClientResponse response = clientService.create(request);
        assertNotNull(response);
        assertEquals("Ivan", response.getFirstName());
        assertEquals("Ivanov", response.getLastName());
        assertEquals(12345L, response.getMdmId());
        assertEquals(ClientResponse.StatusEnum.ACTIVE, response.getStatus());
        assertEquals(savedClient.getId(), response.getId());
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void update_whenClientNotFound_throwsException() {
        UUID clientId = UUID.randomUUID();
        UpdateClientRequest request = new UpdateClientRequest("Ivan", "Ivanov", null);
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());
        assertThrows(ClientNotFoundException.class, () -> clientService.updateClient(clientId, request));
    }

    @Test
    void updateClient_whenClientFound_updatesClient() {
        UUID clientId = UUID.randomUUID();
        UpdateClientRequest request = new UpdateClientRequest("Ivan", "Ivanov", "Ivanovich");
        Client client = Client.builder().firstName("Andrey").lastName("Petrov").mdmId(12345L).build();
        client.setId(clientId);
        client.setStatus(ClientStatus.ACTIVE);
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        client.setCreatedAt(now);
        client.setUpdatedAt(now);
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.save(any(Client.class))).thenReturn(client);
        ClientResponse response = clientService.updateClient(clientId, request);
        assertNotNull(response);
        assertEquals("Ivan", response.getFirstName());
        assertEquals("Ivanov", response.getLastName());
        assertEquals("Ivanovich", response.getMiddleName());
        assertEquals(clientId, response.getId());
        assertEquals(12345L, response.getMdmId());
        assertEquals(ClientResponse.StatusEnum.ACTIVE, response.getStatus());
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void getClients_returnsClientPageResponse() {
        int page = 0;
        int size = 10;
        String lastName = "Petrov";
        Long mdmId = 12345L;

        Client client = Client.builder().firstName("Andrey").lastName("Petrov").mdmId(mdmId).build();
        client.setId(UUID.randomUUID());
        client.setStatus(ClientStatus.ACTIVE);

        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        client.setCreatedAt(now);
        client.setUpdatedAt(now);
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clientPage = new PageImpl<>(List.of(client), pageable, 1);
        when(clientRepository.findByFilters(lastName, mdmId, pageable)).thenReturn(clientPage);
        ClientPageResponse response = clientService.getClients(page, size, lastName, mdmId);
        assertNotNull(response);
        assertEquals(0, response.getPage());
        assertEquals(clientPage.getTotalPages(), response.getTotalPages());
        assertEquals(clientPage.getTotalElements(), response.getTotalElements());
        assertEquals("Andrey", response.getContent().getFirst().getFirstName());
        assertEquals("Petrov", response.getContent().getFirst().getLastName());
        assertEquals(10, response.getSize());
        assertEquals(12345L, response.getContent().getFirst().getMdmId());
        assertEquals(1, response.getContent().size());
    }
}