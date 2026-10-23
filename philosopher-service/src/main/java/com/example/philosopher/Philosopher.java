package com.example.philosopher;

public class Philosopher {
    static long philosopherNumber;

    public enum State {
        THINKING, HUNGRY, EATING
    };
    //TO DO : attribute a unique id trought all the microservices
    private int id = 0;
    private State state;
    // logical clock useful for state chronology
    private long clock = 0;

    public Philosopher(State state) {
        philosopherNumber ++;
        this.state = state;
    }

    public Philosopher() {
        philosopherNumber ++;
        this.state = State.THINKING;
    }

    public int getId() {
        return id;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public long getClock() {
        return clock;
    }

    public void incrementClock() {
        this.clock ++;
    }

}
