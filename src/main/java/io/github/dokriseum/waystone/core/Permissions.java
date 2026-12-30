package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.model.Scope;

/** Alle Rechte an einer Stelle. Wer sie ohne Rechte-Plugin bekommt, steht in der plugin.yml. */
public final class Permissions {

    /** Gilt zusätzlich zu einem Recht und erweitert es auf fremde Wegschreine. */
    public static final String OTHERS_SUFFIX = ".others";

    public static final String ADMIN = "waystone.admin";
    public static final String USE = "waystone.use";
    public static final String CROSS_WORLD = "waystone.use.crossworld";
    public static final String CREATE = "waystone.create";
    public static final String BREAK = "waystone.break";
    public static final String SCOPE_GLOBAL = "waystone.scope.global";
    public static final String SCOPE_LOCAL = "waystone.scope.local";
    public static final String SIGN_EDIT = "waystone.sign.edit";
    public static final String RENAME = "waystone.rename";
    public static final String VISIBILITY = "waystone.visibility";
    public static final String NAME_COLORS = "waystone.name.colors";
    public static final String COMMAND_LIST = "waystone.command.list";
    public static final String COMMAND_INFO = "waystone.command.info";
    public static final String COMMAND_TELEPORT = "waystone.command.teleport";
    public static final String RELOAD = "waystone.reload";
    public static final String BYPASS_COST = "waystone.bypass.cost";
    public static final String BYPASS_COOLDOWN = "waystone.bypass.cooldown";
    public static final String BYPASS_WARMUP = "waystone.bypass.warmup";
    public static final String BYPASS_COMBAT = "waystone.bypass.combat";
    public static final String BYPASS_LIMIT = "waystone.bypass.limit";
    public static final String BYPASS_SCOPE = "waystone.bypass.scope";
    /** Dahinter folgt der Name der Gruppe aus {@code creation.limits.groups}. */
    public static final String LIMIT_PREFIX = "waystone.limit.";

    private Permissions() {}

    public static String of(Scope scope) {
        return scope == Scope.GLOBAL ? SCOPE_GLOBAL : SCOPE_LOCAL;
    }
}
