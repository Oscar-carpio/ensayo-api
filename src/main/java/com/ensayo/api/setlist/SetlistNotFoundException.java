package com.ensayo.api.setlist;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class SetlistNotFoundException extends RuntimeException {

    public SetlistNotFoundException(UUID id) {
        super("Setlist no encontrado: " + id);
    }
}