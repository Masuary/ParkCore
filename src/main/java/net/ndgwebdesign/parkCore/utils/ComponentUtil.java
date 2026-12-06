package net.ndgwebdesign.parkCore.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.List;
import java.util.regex.Pattern;

public final class ComponentUtil {

    private static final Pattern AMPERSAND_COLOR = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern ANY_LEGACY_COLOR = Pattern.compile("[§&][0-9a-fk-orA-FK-OR]");
    private static final Pattern VALID_KEY = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");
    private static final LegacyComponentSerializer SECTION_SERIALIZER = LegacyComponentSerializer.legacySection();
    private static final PlainTextComponentSerializer PLAIN_SERIALIZER = PlainTextComponentSerializer.plainText();

    private ComponentUtil() {
    }

    public static String translateAmpersand(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return AMPERSAND_COLOR.matcher(input).replaceAll("§$1");
    }

    public static String toAmpersand(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return input.replace('§', '&');
    }

    public static String stripColor(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return ANY_LEGACY_COLOR.matcher(input).replaceAll("");
    }

    public static Component legacy(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return SECTION_SERIALIZER.deserialize(translateAmpersand(input));
    }

    public static Component itemText(String input) {
        return legacy(input).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> itemLore(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        return lines.stream().map(ComponentUtil::itemText).toList();
    }

    public static String plain(Component component) {
        if (component == null) {
            return "";
        }
        return PLAIN_SERIALIZER.serialize(component);
    }

    public static boolean isValidKey(String value) {
        return value != null && VALID_KEY.matcher(value).matches();
    }
}
