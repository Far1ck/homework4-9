package com.minibank.service;

import com.minibank.dto.ClientResponse;
import com.minibank.dto.RegisterClientRequest;
import com.minibank.entity.Client;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private ClientService clientService;

    @Test
    void registerClient_ShouldSaveClientAndReturnResponse() {
        RegisterClientRequest request = new RegisterClientRequest("Иван Иванов", "ivan@example.com");
        Client savedClient = new Client(1L, "Иван Иванов", "ivan@example.com");

        when(clientRepository.save(any(Client.class))).thenReturn(savedClient);

        ClientResponse response = clientService.registerClient(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("Иван Иванов", response.name());
        assertEquals("ivan@example.com", response.email());

        ArgumentCaptor<Client> clientCaptor = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(clientCaptor.capture());
        Client capturedClient = clientCaptor.getValue();
        assertNull(capturedClient.getId()); // или capturedClient.id() для record
        assertEquals("Иван Иванов", capturedClient.getName());
        assertEquals("ivan@example.com", capturedClient.getEmail());
    }

    @Test
    void getClients_ShouldReturnListOfClientResponses() {
        List<Client> clients = List.of(
                new Client(1L, "Иван", "ivan@example.com"),
                new Client(2L, "Анна", "anna@example.com")
        );
        when(clientRepository.findAllClients()).thenReturn(clients);

        List<ClientResponse> responses = clientService.getClients();

        assertNotNull(responses);
        assertEquals(2, responses.size());
        assertEquals("Иван", responses.get(0).name());
        assertEquals("Анна", responses.get(1).name());
        verify(clientRepository, times(1)).findAllClients();
    }

    @Test
    void getClients_WhenNoClientsExist_ShouldReturnEmptyList() {
        when(clientRepository.findAllClients()).thenReturn(Collections.emptyList());

        List<ClientResponse> responses = clientService.getClients();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
        verify(clientRepository, times(1)).findAllClients();
    }

    @Test
    void getClient_WhenClientExists_ShouldReturnClientResponse() throws ClientNotFoundException {
        Long clientId = 1L;
        Client client = new Client(clientId, "Иван", "ivan@example.com");
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));

        ClientResponse response = clientService.getClient(clientId);

        assertNotNull(response);
        assertEquals(clientId, response.id());
        assertEquals("Иван", response.name());
        assertEquals("ivan@example.com", response.email());
        verify(clientRepository, times(1)).findById(clientId);
    }

    @Test
    void getClient_WhenClientDoesNotExist_ShouldThrowClientNotFoundException() {
        Long clientId = 99L;
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        ClientNotFoundException exception = assertThrows(
                ClientNotFoundException.class,
                () -> clientService.getClient(clientId)
        );

        assertEquals("Client not found: " + clientId, exception.getMessage());
        verify(clientRepository, times(1)).findById(clientId);
    }
}
