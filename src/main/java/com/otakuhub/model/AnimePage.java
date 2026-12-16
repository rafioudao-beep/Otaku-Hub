package com.otakuhub.model;

import java.util.List;

/** One page of results from a paged AniList query. */
public record AnimePage(List<Anime> items, int page, boolean hasNextPage) {

    public AnimePage {
        items = List.copyOf(items);
    }
}
