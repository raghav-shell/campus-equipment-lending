package edu.sst.campusequipmentlending.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Category tag rules shared by both services. */
final class Tags {

    private Tags() {
    }

    /** Trims and lower-cases tags, so "Camera" and "camera " are stored once. */
    static Set<String> normalize(Collection<String> tags) {
        Set<String> normalized = new HashSet<>();
        for (String tag : tags) {
            normalized.add(tag.strip().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted().toList();
    }

    static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.strip();
    }
}
