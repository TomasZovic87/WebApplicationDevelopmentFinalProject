package com.zovic.fittingservice.service;

public class FittingNotFoundException extends RuntimeException {

    public FittingNotFoundException(Long id) {
        super("No fitting session with id " + id);
    }
}
