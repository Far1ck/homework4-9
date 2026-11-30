package com.minibank.service;

import com.minibank.dto.ClientResponse;
import com.minibank.dto.RegisterClientRequest;
import com.minibank.dto.mapper.ClientMapper;
import com.minibank.entity.Client;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.minibank.dto.mapper.ClientMapper.clientToResponse;

@Service
public class ClientService {

    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    public ClientResponse registerClient(RegisterClientRequest request) {
        return clientToResponse(clientRepository.save(new Client(null, request.name(), request.email())));
    }

    public List<ClientResponse> getClients() {
        List<Client> clients = clientRepository.findAllClients();
        return clients.stream()
                .map(ClientMapper::clientToResponse)
                .toList();
    }

    public ClientResponse getClient(Long clientId) throws ClientNotFoundException {
        return clientToResponse(clientRepository.findById(clientId).orElseThrow(() -> new ClientNotFoundException("Client not found: " + clientId)));
    }
}
