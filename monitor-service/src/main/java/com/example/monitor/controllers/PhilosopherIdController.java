package com.example.monitor.controllers;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.monitor.models.PhilosopherEvent;
import com.example.monitor.services.PhilosopherIdRegistry;


@RestController
public class PhilosopherIdController {

    // declare the App's unique idRegistry
    private final PhilosopherIdRegistry idRegistry;

    // Spring boot attribute the PhilosopherIdRegistry service it created to this.idRegistry
    public PhilosopherIdController(PhilosopherIdRegistry idRegistry) {
        this.idRegistry = idRegistry;
    }

    @PostMapping("/get-new-philosopher-id")
    @ResponseStatus(HttpStatus.CREATED) // Signal a new attribut creation
    public Integer getNewId() {
        Integer id = this.idRegistry.getNextId();
        return id;
    }
    
    // This method request the deletion of a ressource
    @DeleteMapping("/philosopher-identifiers/{id}")
    // PathVariable indicate that the id is in the URL
    public ResponseEntity<Void> freeId(@PathVariable Integer id) {
        if (this.idRegistry.freeId(id)){
            // id was found and free
            return ResponseEntity.noContent().build();
        }
        else{
            // case invalid id
            return ResponseEntity.notFound().build();

        }
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveEvent(@RequestBody PhilosopherEvent event) {
        System.out.println("Philosopher "+ event.id() +" | Event: " + event.type() + " | Clock: "+ event.clock());
        return;
    }
}