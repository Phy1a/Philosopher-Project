package com.example.philosopher;

public record PhilosopherEvent (long id, PhilosopherEventType type, long clock){}
