package com.ensayo.api.setlist;

import java.util.List;
import java.util.UUID;

public record SetlistResponse(
        UUID id,
        String name,
        Long date,
        long createdAt,
        long updatedAt,
        List<SetlistItemResponse> items
) {

    public static SetlistResponse from(Setlist setlist) {
        return new SetlistResponse(
                setlist.getId(),
                setlist.getName(),
                setlist.getDate(),
                setlist.getCreatedAt(),
                setlist.getUpdatedAt(),
                setlist.getItems().stream().map(SetlistItemResponse::from).toList()
        );
    }
}