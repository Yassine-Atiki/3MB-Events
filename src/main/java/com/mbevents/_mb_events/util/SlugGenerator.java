package com.mbevents._mb_events.util;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

@Component
public class SlugGenerator {
    private static final int MAX_LENGTH = 80;

    public String slugify(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String slug = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "")
                .replaceAll("-{2,}", "-");
        return slug.length() <= MAX_LENGTH ? slug : slug.substring(0, MAX_LENGTH).replaceFirst("-+$", "");
    }

    public String uniqueSlug(String base, Predicate<String> exists) {
        String normalized = slugify(base);
        if (!exists.test(normalized)) {
            return normalized;
        }
        for (int suffix = 2; ; suffix++) {
            String ending = "-" + suffix;
            String candidateBase = normalized.length() + ending.length() > MAX_LENGTH
                    ? normalized.substring(0, MAX_LENGTH - ending.length()).replaceFirst("-+$", "")
                    : normalized;
            String candidate = candidateBase + ending;
            if (!exists.test(candidate)) {
                return candidate;
            }
        }
    }
}
