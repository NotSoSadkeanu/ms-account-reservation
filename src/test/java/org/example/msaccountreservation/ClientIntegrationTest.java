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
                .firstName("Ivan")
                .lastName("Ivanov")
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
                .firstName("Pavel")
                .lastName(lastName)
                .mdmId(baseMdmId)
                .build();
        client1.setStatus(ClientStatus.ACTIVE);
        clientRepository.save(client1);

        Client client2 = Client.builder()
                .firstName("Ivan")
                .lastName("Ivanov")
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
                .firstName("Andrey")
                .lastName("Petrov")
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
        assertEquals("Ivan", updatedClient.getFirstName());
        assertEquals("Ivanov", updatedClient.getLastName());
        assertEquals("Ivanovich", updatedClient.getMiddleName());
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
                .firstName("Pavel")
                .lastName("Petrov")
                .mdmId(System.currentTimeMillis())
                .build();
        client.setStatus(ClientStatus.ACTIVE);
        Client savedClient = clientRepository.save(client);
        mockMvc.perform(delete("/api/v1/clients/{clientId}", savedClient.getId()))
                .andExpect(status().isNoContent());
        Client deletedClient = clientRepository.findById(savedClient.getId()).orElseThrow();
        assertEquals(ClientStatus.DELETED, deletedClient.getStatus());
    }

    @Test
    void deleteClient_whenClientHasActiveAccounts() throws Exception {
        Client client = Client.builder()
                .firstName("Ivan")
                .lastName("Petrov")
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
                .firstName("Pavel")
                .lastName("Petrov")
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
}