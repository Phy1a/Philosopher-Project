package com.example.monitor.models;

public record PhilosopherEvent(
    long id,
    PhilosopherEventType type,
    long clock
) {}