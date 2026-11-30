package com.minibank.controller;

import com.minibank.dto.ClientResponse;
import com.minibank.dto.RegisterClientRequest;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.service.ClientService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/client")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @PostMapping
    public ResponseEntity<ClientResponse> registerClient(@Valid @RequestBody RegisterClientRequest request) {
        return ResponseEntity.ok(clientService.registerClient(request));
    }

    @GetMapping
    public ResponseEntity<List<ClientResponse>> getClients() {
        return ResponseEntity.ok(clientService.getClients());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClientResponse> getClient(@PathVariable("id") Long id) throws ClientNotFoundException {
        return ResponseEntity.ok(clientService.getClient(id));
    }
}
