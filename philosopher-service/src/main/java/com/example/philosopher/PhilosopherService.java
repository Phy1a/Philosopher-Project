package com.example.philosopher;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;
import java.util.Random;

@Service
public class PhilosopherService implements CommandLineRunner {
    private final Philosopher philosopher = new Philosopher(Philosopher.State.THINKING);
    private final Random random= new Random();

    @Override
    public void run(String ... args) throws Exception{
        System.out.println("the service of the philosopher is launched");
        new Thread(() -> {
            while(true){
                try{
                    philosopher.setState(Philosopher.State.THINKING);
                    philosopher.incrementClock();
                    System.out.println("The philosopher is thinking [Horloge: " + philosopher.getClock() + "]");

                    Thread.sleep(random.nextInt(3000) + 2000);
                }catch(InterruptedException e){
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }).start();
    }
}
