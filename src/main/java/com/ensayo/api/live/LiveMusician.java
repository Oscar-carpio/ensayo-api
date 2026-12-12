package com.ensayo.api.live;

import com.ensayo.api.user.Avatar;
import java.util.UUID;

public record LiveMusician(UUID id, String name, Avatar avatar) {

    static LiveMusician from(LiveParticipant participant) {
        return new LiveMusician(participant.userId(), participant.name(), participant.avatar());
    }
}
