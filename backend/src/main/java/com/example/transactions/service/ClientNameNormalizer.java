package com.example.transactions.service;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normalizes client names so that "311", "311 - PAPI CABLE" and "PAPI CABLE"
 * are the same client.
 *
 * <p>The important subtlety: stripping the numeric prefix from
 * "311 - PAPI CABLE" gives "PAPI CABLE", but the bare id "311" gives "311".
 * A regex alone can never join those two forms. We therefore build an alias
 * index from the prefixed names first (311 -> PAPI CABLE), then resolve bare
 * numeric usernames through that index.</p>
 */
@Component
public class ClientNameNormalizer {

    /** "311 - PAPI CABLE" (spaces around the dash are optional). */
    private static final Pattern NUMERIC_PREFIX =
            Pattern.compile("^\\s*(\\d+)\\s*-\\s*(.+?)\\s*$");

    /** A username made only of digits, e.g. "311". */
    private static final Pattern NUMERIC_ONLY =
            Pattern.compile("^\\s*(\\d+)\\s*$");

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    /**
     * Key used for comparison and aggregation. Removes a numeric prefix,
     * collapses whitespace and uppercases with Locale.ROOT.
     */
    public String normalizeKey(String raw) {
        return normalizeDisplay(extractBaseName(raw));
    }

    /**
     * Display name. The data is already uppercase in the source file, and the
     * uppercase form is stable across exports, so we use it for the UI too.
     */
    public String displayName(String raw) {
        return normalizeKey(raw);
    }

    /** "311 - PAPI CABLE" -> "PAPI CABLE"; "PAPI CABLE" -> "PAPI CABLE". */
    public String extractBaseName(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.replace('\u00A0', ' ').trim();
        Matcher matcher = NUMERIC_PREFIX.matcher(value);
        if (matcher.matches()) {
            return matcher.group(2).trim();
        }
        return value;
    }

    /** "311 - PAPI CABLE" -> "311"; "PAPI CABLE" -> null. */
    public String extractNumericPrefix(String raw) {
        if (raw == null) {
            return null;
        }
        Matcher matcher = NUMERIC_PREFIX.matcher(raw.replace('\u00A0', ' ').trim());
        return matcher.matches() ? matcher.group(1) : null;
    }

    /** "311" -> "311"; "311 - PAPI CABLE" -> null. */
    public String numericOnly(String raw) {
        if (raw == null) {
            return null;
        }
        Matcher matcher = NUMERIC_ONLY.matcher(raw.replace('\u00A0', ' ').trim());
        return matcher.matches() ? matcher.group(1) : null;
    }

    /**
     * Builds numeric id -> canonical key from all prefixed usernames.
     * If an id appears with different names, the most frequent one wins
     * (ties are broken alphabetically so the result is deterministic).
     */
    public Map<String, String> buildAliasIndex(Collection<String> usernames) {
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        if (usernames != null) {
            for (String username : usernames) {
                String id = extractNumericPrefix(username);
                if (id == null) {
                    continue;
                }
                String key = normalizeKey(username);
                if (key.isEmpty()) {
                    continue;
                }
                counts.computeIfAbsent(id, ignored -> new HashMap<>())
                        .merge(key, 1, Integer::sum);
            }
        }

        Map<String, String> aliases = new HashMap<>();
        counts.forEach((id, byKey) -> {
            String best = byKey.entrySet().stream()
                    .max(Map.Entry.<String, Integer>comparingByValue()
                            .thenComparing(Map.Entry.comparingByKey()))
                    .map(Map.Entry::getKey)
                    .orElse(id);
            aliases.put(id, best);
        });
        return aliases;
    }

    /**
     * Resolves a username to its aggregation key.
     * A bare id uses the alias index; a prefixed name already carries its base.
     */
    public String resolveKey(String username, Map<String, String> aliasIndex) {
        if (username == null) {
            return "";
        }
        String bareId = numericOnly(username);
        if (bareId != null && aliasIndex != null) {
            String alias = aliasIndex.get(bareId);
            if (alias != null) {
                return alias;
            }
        }
        return normalizeKey(username);
    }

    private String normalizeDisplay(String value) {
        if (value == null) {
            return "";
        }
        return WHITESPACE.matcher(value.trim())
                .replaceAll(" ")
                .toUpperCase(Locale.ROOT);
    }
}
