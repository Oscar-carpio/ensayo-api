package com.ensayo.api.sharing;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class InvitationNotFoundException extends RuntimeException {

    public InvitationNotFoundException(UUID setlistId) {
        super("No tienes ninguna invitación para el setlist " + setlistId);
    }
}