package com.example.transactions;

import com.example.transactions.service.ClientNameNormalizer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ClientNameNormalizerTest {

    private final ClientNameNormalizer normalizer = new ClientNameNormalizer();

    @Test
    void stripsNumericPrefix() {
        assertThat(normalizer.normalizeKey("311 - PAPI CABLE")).isEqualTo("PAPI CABLE");
        assertThat(normalizer.normalizeKey("450-MBAPPE CABLE")).isEqualTo("MBAPPE CABLE");
    }

    @Test
    void plainAndPrefixedNamesShareTheSameKey() {
        assertThat(normalizer.normalizeKey("311 - PAPI CABLE"))
                .isEqualTo(normalizer.normalizeKey("PAPI CABLE"));
        assertThat(normalizer.normalizeKey("PAPI CABLE"))
                .isEqualTo(normalizer.normalizeKey("  papi   cable "));
    }

    @Test
    void bareNumericIdResolvesThroughAliasIndex() {
        Map<String, String> aliases = normalizer.buildAliasIndex(
                List.of("311", "311 - PAPI CABLE", "PAPI CABLE", "450 - MBAPPE CABLE"));

        assertThat(aliases).containsEntry("311", "PAPI CABLE");
        assertThat(normalizer.resolveKey("311", aliases)).isEqualTo("PAPI CABLE");
        assertThat(normalizer.resolveKey("311 - PAPI CABLE", aliases)).isEqualTo("PAPI CABLE");
        assertThat(normalizer.resolveKey("PAPI CABLE", aliases)).isEqualTo("PAPI CABLE");
        assertThat(normalizer.resolveKey("450", aliases)).isEqualTo("MBAPPE CABLE");
    }

    @Test
    void unknownNumericIdStaysNumeric() {
        Map<String, String> aliases = normalizer.buildAliasIndex(List.of("311 - PAPI CABLE"));
        assertThat(normalizer.resolveKey("316", aliases)).isEqualTo("316");
    }

    @Test
    void uppercaseAndTrimForComparison() {
        assertThat(normalizer.normalizeKey("  mbappe cable  ")).isEqualTo("MBAPPE CABLE");
    }

    @Test
    void handlesNullAndBlankInput() {
        assertThat(normalizer.normalizeKey(null)).isEmpty();
        assertThat(normalizer.normalizeKey("   ")).isEmpty();
        assertThat(normalizer.extractNumericPrefix("PAPI CABLE")).isNull();
        assertThat(normalizer.numericOnly("311 - PAPI CABLE")).isNull();
    }

    @Test
    void aliasConflictUsesMostFrequentName() {
        Map<String, String> aliases = normalizer.buildAliasIndex(
                List.of("311 - PAPI CABLE", "311 - PAPI CABLE", "311 - OTHER NAME"));
        assertThat(aliases).containsEntry("311", "PAPI CABLE");
    }
}
