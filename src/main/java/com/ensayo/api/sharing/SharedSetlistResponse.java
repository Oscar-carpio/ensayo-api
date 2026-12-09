package com.ensayo.api.sharing;

import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.user.UserSummary;
import java.util.List;
import java.util.UUID;

// Todo lo necesario para ver el setlist SIN tener las canciones en tu repertorio
public record SharedSetlistResponse(
        UUID id,
        String name,
        Long date,
        long updatedAt,
        UserSummary owner,
        // Tu rol en este setlist: la app enseña los botones de editar solo si eres EDITOR
        MemberRole myRole,
        List<SharedSongResponse> songs
) {
}