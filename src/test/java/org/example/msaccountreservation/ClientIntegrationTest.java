package org.example.msaccountreservation;

import org.example.msaccountreservation.entity.Account;
import org.example.msaccountreservation.entity.AccountStatus;
import org.example.msaccountreservation.repository.AccountRepository;
import org.example.msaccountreservation.repository.AccountStatusRepository;
import org.example.msaccountreservation.repository.ClientRepository;
import org.example.msaccountreservation.entity.Client;
import org.example.msaccountreservation.entity.ClientStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.springframework.http.MediaType;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClientIntegrationTest {
    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountStatusRepository accountStatusRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void createClient_whenRequestIsValid() throws Exception {
        long mdmId = System.currentTimeMillis();
        String requestBody = """
                {
                    "mdmId": %d,
                    "firstName": "Ivan",
                    "lastName": "Ivanov",
                    "middleName": "Ivanov",
                    "citizenship": "RU",
                    "clientType": "INDIVIDUAL",
                    "documentNumber": "123456",
                    "documentSeries": "1234",
                    "documentType": "PASSPORT"
                }
                """.formatted(mdmId);
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mdmId").value(mdmId))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.lastName").value("Ivanov"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createClient_whenMdmIdAlreadyExists() throws Exception {
        long mdmId = System.currentTimeMillis();
        String requestBody = """
                {
                    "mdmId": %d,
                    "firstName": "Ivan",
                    "lastName": "Ivanov"
                }
                """.formatted(mdmId);
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CLIENT_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.statusCode").value(409));
    }

    @Test
    void createClient_whenMdmIdIsMissing() throws Exception {
        String requestBody = """
                {
                    "firstName": "Ivan",
                    "lastName": "Ivanov"
                }
                """;
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.statusCode").value(400));
    }

    @Test
    void findClient_whenClientIdExists() throws Exception {
        Client client = Client.builder()
                .fullName("Ivanov Ivan")
                .mdmId(System.currentTimeMillis())
                .build();
        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        mockMvc.perform(get("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedClient.getId().toString()))
                .andExpect(jsonPath("$.mdmId").value(savedClient.getMdmId()))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.lastName").value("Ivanov"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.hasAccounts").value(false));
    }

    @Test
    void findClient_whenClientDoesNotExist() throws Exception {
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/clients/{clientId}", clientId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("CLIENT_NOT_FOUND"))
                .andExpect(jsonPath("$.statusCode").value(404));
    }

    @Test
    void getClients_whenFiltered_returnsMatchingClients() throws Exception {
        long baseMdmId = System.currentTimeMillis();
        String lastName = "Petrov" + baseMdmId;
        Client client1 = Client.builder()
                .fullName(lastName + " Pavel")
                .mdmId(baseMdmId)
                .build();
        client1.setStatus(ClientStatus.ACTIVE);
        clientRepository.save(client1);
        Client saved = clientRepository.findById(client1.getId()).orElseThrow();

        Client client2 = Client.builder()
                .fullName("Ivanov Ivan")
                .mdmId(baseMdmId + 1)
                .build();
        client2.setStatus(ClientStatus.ACTIVE);
        clientRepository.save(client2);
        mockMvc.perform(get("/api/v1/clients")
                        .param("page", "0")
                        .param("size", "10")
                        .param("lastName", lastName))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("Pavel"))
                .andExpect(jsonPath("$.content[0].lastName").value(lastName))
                .andExpect(jsonPath("$.content[0].citizenship").doesNotExist())
                .andExpect(jsonPath("$.content[0].clientType").doesNotExist())
                .andExpect(jsonPath("$.content[0].documentNumber").doesNotExist())
                .andExpect(jsonPath("$.content[0].documentSeries").doesNotExist())
                .andExpect(jsonPath("$.content[0].documentType").doesNotExist())
                .andExpect(jsonPath("$.content[0].createdAt").doesNotExist())
                .andExpect(jsonPath("$.content[0].updatedAt").doesNotExist());
    }

    @Test
    void updateClient_whenClientIdExists() throws Exception {
        Client client = Client.builder()
                .fullName("Petrov Andrey")
                .mdmId(System.currentTimeMillis())
                .build();
        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        String requestBody = """
                {
                    "firstName": "Ivan",
                    "lastName": "Ivanov",
                    "middleName": "Ivanovich"
                }
                """;
        mockMvc.perform(put("/api/v1/clients/{clientId}", savedClient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedClient.getId().toString()))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.lastName").value("Ivanov"))
                .andExpect(jsonPath("$.middleName").value("Ivanovich"));

        Client updatedClient = clientRepository.findById(savedClient.getId()).orElseThrow();
        assertEquals("Ivanov Ivan Ivanovich", updatedClient.getFullName());
    }

    @Test
    void updateClient_whenClientDoesNotExist() throws Exception {
        UUID clientId = UUID.randomUUID();
        String requestBody = """
                {
                    "firstName": "Ivan",
                    "lastName": "Ivanov",
                    "middleName": "Ivanovich"
                }
                """;
        mockMvc.perform(put("/api/v1/clients/{clientId}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("CLIENT_NOT_FOUND"))
                .andExpect(jsonPath("$.statusCode").value(404));
    }

    @Test
    void deleteClient_whenClientExistsAndHasNoActiveAccounts() throws Exception {
        Client client = Client.builder()
                .fullName("Petrov Pavel")
                .mdmId(System.currentTimeMillis())
                .build();
        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        mockMvc.perform(delete("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isNoContent());
        Client deletedClient = clientRepository.findById(savedClient.getId()).orElseThrow();
        assertEquals(ClientStatus.DELETED, deletedClient.getStatus());
        mockMvc.perform(get("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELETED"));
    }

    @Test
    void deleteClient_whenClientHasActiveAccounts() throws Exception {
        Client client = Client.builder()
                .fullName("Petrov Ivan")
                .mdmId(System.currentTimeMillis())
                .build();

        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        AccountStatus createdStatus = accountStatusRepository.findByName("CREATED").orElseThrow();
        Account account = Account.builder()
                .accountType("CURRENT")
                .currencyCode("RUB")
                .client(savedClient)
                .status(createdStatus)
                .build();
        accountRepository.save(account);
        mockMvc.perform(delete("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CLIENT_HAS_ACTIVE_ACCOUNTS"))
                .andExpect(jsonPath("$.statusCode").value(409));
        Client uncreatedClient = clientRepository.findById(savedClient.getId()).orElseThrow();
        assertEquals(ClientStatus.ACTIVE, uncreatedClient.getStatus());
    }

    @Test
    void checkClientExists_whenClientExists() throws Exception {
        Client client = Client.builder()
                .fullName("Petrov Andrey")
                .mdmId(System.currentTimeMillis())
                .build();
        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        mockMvc.perform(get("/api/v1/clients/{clientId}/exists", savedClient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(true))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void checkClientExists_whenClientDoesNotExist() throws Exception {
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/clients/{clientId}/exists", clientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(false))
                .andExpect(jsonPath("$.status").value(nullValue()));
    }

    @Test
    void createClient_whenMiddleNameIsMissing_succeeds() throws Exception {
        long mdmId = System.currentTimeMillis();

        String requestBody = """
            {
                "mdmId": %d,
                "firstName": "Ivan",
                "lastName": "Ivanov"
            }
            """.formatted(mdmId);

        var result = mockMvc.perform(
                        post("/api/v1/clients")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.lastName").value("Ivanov"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        String clientId = com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        Client savedClient = clientRepository.findById(UUID.fromString(clientId))
                .orElseThrow();

        assertEquals("Ivanov Ivan", savedClient.getFullName());
    }

    @Test
    void updateClient_whenMiddleNameIsNull_clearsMiddleName() throws Exception {
        Client client = Client.builder()
                .fullName("Ivanov Ivan Ivanovich")
                .mdmId(System.currentTimeMillis())
                .build();

        client.setStatus(ClientStatus.ACTIVE);

        Client savedClient = clientRepository.save(client);

        String requestBody = """
            {
                "firstName": "Ivan",
                "lastName": "Ivanov",
                "middleName": null
            }
            """;

        mockMvc.perform(put("/api/v1/clients/{clientId}", savedClient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.lastName").value("Ivanov"))
                .andExpect(jsonPath("$.middleName").value(nullValue()));

        Client updatedClient = clientRepository.findById(savedClient.getId())
                .orElseThrow();

        assertEquals("Ivanov Ivan", updatedClient.getFullName());
    }

    @Test
    void updateClient_whenMiddleNameIsMissing_returnsBadRequest() throws Exception {
        Client client = Client.builder()
                .fullName("Ivanov Ivan Ivanovich")
                .mdmId(System.currentTimeMillis())
                .build();

        client.setStatus(ClientStatus.ACTIVE);

        Client savedClient = clientRepository.save(client);

        String requestBody = """
            {
                "firstName": "Petr",
                "lastName": "Petrov"
            }
            """;

        mockMvc.perform(put("/api/v1/clients/{clientId}", savedClient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        Client unchangedClient = clientRepository.findById(savedClient.getId())
                .orElseThrow();

        assertEquals("Ivanov Ivan Ivanovich", unchangedClient.getFullName());
    }

    @Test
    void findClient_whenClientHasHyphenatedLastNameAndDeletedStatus()
            throws Exception {

        Client client = Client.builder()
                .fullName("Ivanov-Petrov Ivan Ivanovich")
                .mdmId(System.currentTimeMillis())
                .build();

        client.setStatus(ClientStatus.DELETED);

        Client savedClient = clientRepository.save(client);

        mockMvc.perform(get("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Ivanov-Petrov"))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.middleName").value("Ivanovich"))
                .andExpect(jsonPath("$.status").value("DELETED"));
    }

    @Test
    void getClients_whenFilteredByHyphenatedLastName_returnsMatchingClient()
            throws Exception {

        long mdmId = System.currentTimeMillis();
        String lastName = "Ivanov-Petrov-" + mdmId;

        Client client = Client.builder()
                .fullName(lastName + " Ivan Ivanovich")
                .mdmId(mdmId)
                .build();

        client.setStatus(ClientStatus.ACTIVE);
        clientRepository.save(client);

        mockMvc.perform(get("/api/v1/clients")
                        .param("page", "0")
                        .param("size", "10")
                        .param("lastName", lastName))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lastName").value(lastName))
                .andExpect(jsonPath("$.content[0].firstName").value("Ivan"))
                .andExpect(jsonPath("$.content[0].middleName").value("Ivanovich"));
    }
}