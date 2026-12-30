package io.github.dokriseum.waystone.config;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Farbcodes übersetzen und fremde Eingaben säubern. */
public final class Text {

    private static final char SECTION = '\u00A7';
    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern SECTION_CODE = Pattern.compile(SECTION + ".?");
    private static final Pattern UNWANTED = Pattern.compile("[\\p{Cntrl}\\p{Co}\\p{Cs}\\p{Zl}\\p{Zp}]");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private Text() {}

    /** Übersetzt {@code &a} und {@code &#rrggbb} in Farben. */
    public static String color(String input) {
        Matcher matcher = HEX.matcher(input);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            StringBuilder hex = new StringBuilder().append(SECTION).append('x');
            for (char digit : matcher.group(1).toCharArray()) {
                hex.append(SECTION).append(digit);
            }
            matcher.appendReplacement(result, hex.toString());
        }
        matcher.appendTail(result);
        return CODE.matcher(result).replaceAll(SECTION + "$1");
    }

    /** Entfernt alle Farben. */
    public static String plain(String input) {
        return SECTION_CODE.matcher(input).replaceAll("");
    }

    /** Entfernt Farben, Steuerzeichen und doppelte Leerzeichen aus einer Eingabe. */
    public static String sanitize(String input) {
        // Erst Leerraum vereinheitlichen: Tabulatoren sind auch Steuerzeichen und trennen Wörter.
        String spaced = SPACES.matcher(plain(input)).replaceAll(" ");
        return UNWANTED.matcher(spaced).replaceAll("").strip();
    }
}
