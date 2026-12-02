package com.example.philosopher;

public class Philosopher {
    static long philosopherNumber;

    public enum State {
        DONE, THINKING, HUNGRY, EATING
    };
    //TO DO : attribute a unique id trought all the microservices
    private Integer id = -1;
    private State state;
    // logical clock useful for state chronology
    private long clock = 0;

    public Philosopher(State state) {
        philosopherNumber ++;
        this.state = state;
    }

    public Philosopher() {
        philosopherNumber ++;
        this.state = State.DONE;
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

    // synchronized: from part 3.3 the clock is also updated by the HTTP threads
    // receiving messages, not only by the philosopher loop
    public synchronized long getClock() {
        return clock;
    }

    public synchronized void incrementClock() {
        this.clock ++;
    }

    // Lamport rule when a message is received: jump after the sender's clock,
    // so a reception always comes after its emission in the clock order
    public synchronized long updateClock(long receivedClock) {
        this.clock = Math.max(this.clock, receivedClock) + 1;
        return this.clock;
    }

    public void setId(Integer id){
        this.id = id;
    }

}
