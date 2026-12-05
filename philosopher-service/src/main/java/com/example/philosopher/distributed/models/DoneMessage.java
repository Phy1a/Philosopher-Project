package com.example.philosopher.distributed.models;

public record DoneMessage(ForkRequest request, long clock){}
