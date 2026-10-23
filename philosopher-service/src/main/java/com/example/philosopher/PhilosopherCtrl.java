package com.example.philosopher;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PhilosopherCtrl {
    
    @GetMapping("/hello")
    public String hello() {
        return "Hello World! \n";
    }
}
