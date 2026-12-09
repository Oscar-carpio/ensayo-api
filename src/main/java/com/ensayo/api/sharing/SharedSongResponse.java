package com.ensayo.api.sharing;

import com.ensayo.api.song.SongResponse;

// Una canción dentro de un setlist compartido: la canción entera + su sitio y su transposición
public record SharedSongResponse(int position, int semitones, SongResponse song) {
}