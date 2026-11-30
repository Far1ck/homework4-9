package com.minibank.controller;

import com.minibank.dto.AccountResponse;
import com.minibank.dto.OpenAccountRequest;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(@Valid @RequestBody OpenAccountRequest accountRequest) throws ClientNotFoundException {
        return ResponseEntity.ok(accountService.openAccount(accountRequest));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable("id") Long id) throws AccountNotFountException {
        return ResponseEntity.ok(accountService.getAccount(id));
    }
}
