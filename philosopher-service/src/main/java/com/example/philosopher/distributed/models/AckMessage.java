package com.example.philosopher.distributed.models;

public record AckMessage (ForkRequest request, Integer senderId, long clock){}
