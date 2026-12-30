package io.github.dokriseum.waystone.model;

/** Wer einen Wegschrein benutzen darf. */
public enum Visibility {
    PUBLIC,
    PRIVATE;

    public Visibility toggled() {
        return this == PUBLIC ? PRIVATE : PUBLIC;
    }
}
