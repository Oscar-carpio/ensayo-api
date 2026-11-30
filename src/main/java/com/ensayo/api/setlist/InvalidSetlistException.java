package com.ensayo.api.setlist;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidSetlistException extends RuntimeException {

    public InvalidSetlistException(String message) {
        super(message);
    }
}