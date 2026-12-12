package com.ensayo.api.user;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// 400: por ejemplo, un avatar que no está en la lista
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidProfileException extends RuntimeException {

    public InvalidProfileException(String message) {
        super(message);
    }
}