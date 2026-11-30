package com.ensayo.api.sync;

import com.ensayo.api.setlist.SetlistResponse;
import com.ensayo.api.song.SongResponse;
import java.util.List;
import java.util.UUID;

public record SyncResponse(
        long serverTime,
        List<SongResponse> songs,
        List<UUID> deletedSongIds,
        List<SetlistResponse> setlists,
        List<UUID> deletedSetlistIds
) {
}