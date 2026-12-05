package com.example.philosopher.distributed.services;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import com.example.philosopher.distributed.models.ForkRequest;
import com.example.philosopher.distributed.models.ForkToken;

@Service
public class DistributedForkRegistry {
    
    private final TreeSet<ForkRequest> forkRequestsTree = new TreeSet<>();
    private final Set<ForkToken> tokens;
    private Integer philosopherId;

    public synchronized void initialize(Integer philosopherId){
        this.philosopherId = philosopherId;
        this.tokens.clear();
        addToken(new ForkToken(philosopherId));
    }

    public DistributedForkRegistry(){
        this.tokens = new HashSet<>();
    }

    public synchronized boolean addToken(ForkToken token){
        if (!this.tokens.contains(token)){
            this.tokens.add(token);
            return true;
        }
        return false;
    }

    public synchronized boolean removeToken(ForkToken token){
        return this.tokens.remove(token);
    }

    public synchronized Set<ForkToken> getTokens() {
        HashSet<ForkToken> tokensCopy = new HashSet<>(tokens);
        return tokensCopy;
    }

    public synchronized  int getTokensCount() {
        return this.tokens.size();
    }

    public synchronized void addRequest(ForkRequest request){
        this.forkRequestsTree.add(request);
    }

    public synchronized void removeRequest(ForkRequest request){
        this.forkRequestsTree.remove(request);
    }

    // if the tree is empty, the first method raises an exception, so we return null instead
    public synchronized ForkRequest readFirstRequest() {
        return forkRequestsTree.isEmpty() 
            ? null 
            : forkRequestsTree.first();
    }

    public synchronized List<ForkRequest> getRequests() {
        return new ArrayList<>(this.forkRequestsTree);
    }

}
