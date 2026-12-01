package com.campusgrid.dao;

public class BookingConflictException extends Exception {
    public BookingConflictException(String message) {
        super(message);
    }
}