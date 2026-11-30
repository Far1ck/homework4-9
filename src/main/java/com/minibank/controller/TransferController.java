package com.minibank.controller;

import com.minibank.dto.TransferRequest;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.InsufficientFundsException;
import com.minibank.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transfer")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<String> transfer(@Valid @RequestBody TransferRequest request) throws AccountNotFountException, InsufficientFundsException {
        transferService.transfer(request);
        return ResponseEntity.ok("The funds have been successfully transferred: " + request.amount());
    }
}
