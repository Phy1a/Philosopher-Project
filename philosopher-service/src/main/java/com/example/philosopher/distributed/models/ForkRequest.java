package com.example.philosopher.distributed.models;

public record ForkRequest ( long philosopherId, long timeStamp) implements Comparable<ForkRequest>{
    @Override
    public int compareTo(ForkRequest other){

        // Compare first the two timeStamp and take the most ancien one so the lower clock value
        int comparison = Long.compare(this.timeStamp, other.timeStamp());

        if (comparison == 0){
            comparison = Long.compare(this.philosopherId, other.philosopherId());
        }
        return comparison;
    }
}