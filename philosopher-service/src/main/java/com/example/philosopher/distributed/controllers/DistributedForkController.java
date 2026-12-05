package com.example.philosopher.distributed.controllers;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import com.example.philosopher.distributed.models.*;
import com.example.philosopher.distributed.services.*;

@RestController
@RequestMapping("/distributed")
public class DistributedForkController {

    private final DistributedForkService distributedService;
    private final DistributedForkRegistry registry;

    public DistributedForkController(
        DistributedForkService distributedService,
        DistributedForkRegistry registry
    ) {
        this.distributedService = distributedService;
        this.registry = registry;
    }

    @PostMapping("/request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveRequest(
        @RequestBody RequestMessage message
    ) {
        distributedService.receiveRequest(message);
    }

    @PostMapping("/token")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveToken(
        @RequestBody TokenMessage message
    ) {
        distributedService.receiveToken(message);
    }

    @PostMapping("/done")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveDone(
        @RequestBody DoneMessage message
    ) {
        distributedService.receiveDone(message);
    }

    @PostMapping("/ack")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveAck(
        @RequestBody AckMessage message
    ) {
        distributedService.receiveAck(message);
    }

    @GetMapping("/tokens")
    public java.util.Set<ForkToken> getTokens() {
        return registry.getTokens();
    }

    @GetMapping("/requests")
    public java.util.List<ForkRequest> getRequests() {
        return registry.getRequests();
    }
}