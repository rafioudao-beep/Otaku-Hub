package com.otakuhub.model;

/** Episode counts of one anime: total (0 if unknown) and already aired (-1 if unknown). */
public record AiringInfo(int totalEpisodes, int airedEpisodes) {
}
