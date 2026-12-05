package com.example.philosopher.distributed.models;

public record RequestMessage( ForkRequest request, long clock) {}

