package com.ensayo.api.sharing;

import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.user.UserSummary;
import java.util.UUID;

// Lo que ve el músico en su aviso: "Lidia te invita a Domingo (5 canciones) como lector"
public record InvitationResponse(
        UUID setlistId,
        String setlistName,
        Long date,
        int songCount,
        UserSummary owner,
        MemberRole role,
        long createdAt
) {
}