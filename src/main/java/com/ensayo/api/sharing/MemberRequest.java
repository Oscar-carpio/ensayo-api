package com.ensayo.api.sharing;

import com.ensayo.api.setlist.MemberRole;

// Cuerpo opcional de PUT /members/{userId}. Sin cuerpo (o sin role) = VIEWER
public record MemberRequest(MemberRole role) {
}