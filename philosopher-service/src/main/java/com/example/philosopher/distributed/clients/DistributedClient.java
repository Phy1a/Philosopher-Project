package com.example.philosopher.distributed.clients;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.example.philosopher.distributed.models.*;

@Service
public class DistributedClient {

    private final RestClient restClient;

    public DistributedClient(RestClient.Builder builder) {
        // without a timeout, a philosopher that stops answering would block our sending thread forever
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(2000);
        this.restClient = builder.requestFactory(factory).build();
    }

    public void sendRequest(
        String peerUrl, RequestMessage message
    ) {
        send(peerUrl, "/distributed/request", message);
    }

    public void sendToken(
        String peerUrl, TokenMessage message
    ) {
        send(peerUrl, "/distributed/token", message);
    }

    public void sendDone(
        String peerUrl, DoneMessage message
    ) {
        send(peerUrl, "/distributed/done", message);
    }

    public void sendAck(
        String peerUrl, AckMessage message
    ) {
        send(peerUrl, "/distributed/ack", message);
    }

    private void send(
        String peerUrl, String endpoint, Object message
    ) {
        restClient.post()
            .uri(peerUrl + endpoint)
            .body(message)
            .retrieve()
            .toBodilessEntity();
    }
}