package com.big.dreamer.doccentral.document.render;

import java.util.List;

/** Format-neutral legal document assembled before Word or PDF rendering. */
public record LegalDocument(List<Section> sections) {
    public LegalDocument {
        sections = List.copyOf(sections);
    }

    public record Section(String text, List<Signature> signatures, Table table, boolean newPage) {
        public Section(String text, List<Signature> signatures) {
            this(text, signatures, null, true);
        }

        public Section {
            signatures = signatures == null ? List.of() : List.copyOf(signatures);
        }
    }

    public record Table(List<String> headings, List<List<String>> rows) {
        public Table {
            headings = List.copyOf(headings);
            rows = rows.stream().map(List::copyOf).toList();
        }
    }

    public record Signature(String name, String title) {
    }
}
