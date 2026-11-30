package com.minibank.dto.mapper;

import com.minibank.dto.ClientResponse;
import com.minibank.entity.Client;

import java.util.List;

public class ClientMapper {
    public static ClientResponse clientToResponse(Client client) {
        List<ClientResponse.Account> accounts = client.getAccounts().stream()
                .map(account -> new ClientResponse.Account(account.getId(),
                        account.getAccountNumber(),
                        account.getBalance()))
                .toList();
        return new ClientResponse(client.getId(), client.getName(), client.getEmail(), accounts);
    }
}
