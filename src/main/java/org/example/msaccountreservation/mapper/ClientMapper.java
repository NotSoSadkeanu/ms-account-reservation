package org.example.msaccountreservation.mapper;

import org.example.msaccountreservation.dto.*;
import org.example.msaccountreservation.entity.Client;
import org.mapstruct.*;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Mapper(
        componentModel = "spring",
        builder = @org.mapstruct.Builder(disableBuilder = true)
)
public interface ClientMapper {
    @Mapping(target = "firstName", ignore = true)
    @Mapping(target = "lastName", ignore = true)
    @Mapping(target = "middleName", ignore = true)
    ClientResponse toResponse(Client client);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "fullName", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    Client toClient(CreateClientRequest request);

    @Mapping(target = "firstName", ignore = true)
    @Mapping(target = "lastName", ignore = true)
    @Mapping(target = "middleName", ignore = true)
    @Mapping(target = "hasAccounts", constant = "false")
    ClientInfoResponse toInfoResponse(Client client);

    @Mapping(target = "firstName", ignore = true)
    @Mapping(target = "lastName", ignore = true)
    @Mapping(target = "middleName", ignore = true)
    ClientListItemResponse toListItemResponse(Client client);

    @BeanMapping(ignoreByDefault = true)
    void updateClient(UpdateClientRequest request, @MappingTarget Client client);

    @AfterMapping
    default void buildFullNameOnCreate(CreateClientRequest request, @MappingTarget Client client) {
        client.setFullName(buildFullName(request.getLastName(), request.getFirstName(), request.getMiddleName()));
    }

    @AfterMapping
    default void splitFullName(Client client, @MappingTarget ClientInfoResponse response) {
        NameParts parts = split(client.getFullName());
        response.setLastName(parts.lastName());
        response.setFirstName(parts.firstName());
        response.setMiddleName(parts.middleName());
    }

    @AfterMapping
    default void splitFullName(Client client, @MappingTarget ClientListItemResponse response) {
        NameParts parts = split(client.getFullName());
        response.setLastName(parts.lastName());
        response.setFirstName(parts.firstName());
        response.setMiddleName(parts.middleName());
    }

    @AfterMapping
    default void splitFullName(Client client, @MappingTarget ClientResponse response) {
        NameParts parts = split(client.getFullName());
        response.setLastName(parts.lastName());
        response.setFirstName(parts.firstName());
        response.setMiddleName(parts.middleName());
    }

    @AfterMapping
    default void buildFullNameOnUpdate(UpdateClientRequest request, @MappingTarget Client client) {
        client.setFullName(buildFullName(
                request.getLastName(),
                request.getFirstName(),
                request.getMiddleName()
        ));
    }

    private static String buildFullName(String lastName, String firstName, String middleName) {
        String result = Stream.of(lastName, firstName, middleName)
                .filter(i -> i != null && !i.isBlank())
                .map(String::strip)
                .collect(Collectors.joining(" "));
        return result.isEmpty() ? null : result;
    }

    private static NameParts split(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalStateException("Client full name is empty");
        }
        String[] tokens = fullName.strip().split("\\s+");
        if (tokens.length < 2 || tokens.length > 3) {
            throw new IllegalStateException("Invalid client full name: " + fullName);
        }
        return new NameParts(
                tokens[0],
                tokens[1],
                tokens.length == 3 ? tokens[2] : null
        );
    }

    record NameParts(
            String lastName,
            String firstName,
            String middleName
    ) {
    }

    default OffsetDateTime map(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}