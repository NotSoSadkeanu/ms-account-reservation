package org.example.msaccountreservation.mapper;

import org.example.msaccountreservation.dto.*;
import org.example.msaccountreservation.entity.Client;
import org.example.msaccountreservation.entity.ClientStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClientMapperTest {

    private final ClientMapper clientMapper =
            Mappers.getMapper(ClientMapper.class);

    @Test
    void toClient_whenMiddleNameExists_combinesFullName() {
        CreateClientRequest request = new CreateClientRequest(12345L)
                .firstName("Ivan")
                .lastName("Ivanov")
                .middleName("Ivanovich");

        Client client = clientMapper.toClient(request);

        assertEquals("Ivanov Ivan Ivanovich", client.getFullName());
        assertEquals(12345L, client.getMdmId());
        assertEquals(ClientStatus.ACTIVE, client.getStatus());
    }

    @Test
    void toClient_whenMiddleNameIsNull_combinesFullNameWithoutMiddleName() {
        CreateClientRequest request = new CreateClientRequest(12345L)
                .firstName("Ivan")
                .lastName("Ivanov");

        Client client = clientMapper.toClient(request);

        assertEquals("Ivanov Ivan", client.getFullName());
        assertEquals("Ivanov Ivan", client.getFullName());
    }

    @Test
    void toResponse_mapsDeletedStatus() {
        UUID clientId = UUID.randomUUID();

        Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant updatedAt = Instant.parse("2026-01-01T11:00:00Z");

        Client client = Client.builder()
                .fullName("Ivanov Ivan Ivanovich")
                .mdmId(12345L)
                .build();

        client.setId(clientId);
        client.setStatus(ClientStatus.DELETED);
        client.setCreatedAt(createdAt);
        client.setUpdatedAt(updatedAt);

        ClientResponse response = clientMapper.toResponse(client);

        assertEquals("Ivanov", response.getLastName());
        assertEquals("Ivan", response.getFirstName());
        assertEquals("Ivanovich", response.getMiddleName());
        assertEquals(ClientResponse.StatusEnum.DELETED, response.getStatus());
        assertEquals(clientId, response.getId());
        assertEquals(createdAt.atOffset(ZoneOffset.UTC), response.getCreatedAt());
        assertEquals(updatedAt.atOffset(ZoneOffset.UTC), response.getUpdatedAt());
    }

    @Test
    void updateClient_whenMiddleNameIsNull_clearsMiddleName() {
        UpdateClientRequest request =
                new UpdateClientRequest("Ivan", "Ivanov", null);

        Client client = Client.builder()
                .fullName("Petrov Andrey Ivanovich")
                .mdmId(12345L)
                .build();

        client.setStatus(ClientStatus.ACTIVE);

        UUID clientId = UUID.randomUUID();
        client.setId(clientId);

        clientMapper.updateClient(request, client);

        assertEquals("Ivanov Ivan", client.getFullName());
        assertEquals(clientId, client.getId());
        assertEquals(ClientStatus.ACTIVE, client.getStatus());
        assertEquals(12345L, client.getMdmId());
    }

    @Test
    void toInfoResponse_mapsClientCorrectly() {
        Client client = Client.builder()
                .fullName("Ivanov Ivan Ivanovich")
                .mdmId(12345L)
                .build();

        client.setId(UUID.randomUUID());
        client.setStatus(ClientStatus.ACTIVE);

        ClientInfoResponse response = clientMapper.toInfoResponse(client);

        assertEquals("Ivan", response.getFirstName());
        assertEquals("Ivanov", response.getLastName());
        assertEquals("Ivanovich", response.getMiddleName());
        assertEquals(12345L, response.getMdmId());
        assertEquals(ClientInfoResponse.StatusEnum.ACTIVE, response.getStatus());
        assertFalse(response.getHasAccounts());
    }

    @Test
    void toListItemResponse_mapsClientCorrectly() {
        Client client = Client.builder()
                .fullName("Petrov Andrey")
                .mdmId(12345L)
                .build();

        client.setId(UUID.randomUUID());
        client.setStatus(ClientStatus.DELETED);

        ClientListItemResponse response =
                clientMapper.toListItemResponse(client);

        assertEquals("Petrov", response.getLastName());
        assertEquals("Andrey", response.getFirstName());
        assertNull(response.getMiddleName());
        assertEquals(12345L, response.getMdmId());
        assertEquals(ClientListItemResponse.StatusEnum.DELETED, response.getStatus());
    }
}