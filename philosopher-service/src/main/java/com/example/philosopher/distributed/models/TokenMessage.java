package com.example.philosopher.distributed.models;

public record TokenMessage(ForkToken token, ForkRequest request, Integer senderId, long clock) {}
