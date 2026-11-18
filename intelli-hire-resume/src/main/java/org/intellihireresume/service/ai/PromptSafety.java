package org.aibles.intellihireresume.service.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plan section 6.3, for prompts that carry user text (JD, CV):
 * the text goes in a clearly delimited data block the model is told never to obey, and contact data
 * (email, phone) is removed first because no JD prompt needs it.
 */
public final class PromptSafety {

    static final String EMAIL_MASK = "[email]";
    static final String PHONE_MASK = "[phone]";

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    /** +84 912 345 678, 0912.345.678, (028) 3812 3456: starts with + or 0, 9-12 digits. Years never start with 0. */
    private static final Pattern PHONE = Pattern.compile("(?<![\\w+])(?:\\+\\d{1,3}|\\(?0)(?:[\\s.()-]{0,2}\\d){8,11}(?!\\d)");

    private PromptSafety() {
    }

    /** Masks emails and phone numbers; null stays null. */
    public static String stripContacts(String text) {
        if (text == null) {
            return null;
        }
        String noEmail = EMAIL.matcher(text).replaceAll(Matcher.quoteReplacement(EMAIL_MASK));
        return PHONE.matcher(noEmail).replaceAll(Matcher.quoteReplacement(PHONE_MASK));
    }

    /**
     * {@code <tag>text</tag>}. Any copy of the tag inside the text is removed, so the text cannot close the block
     * early and pretend to be instructions.
     */
    public static String dataBlock(String tag, String text) {
        String safe = (text == null ? "" : text)
                .replaceAll("(?i)</?\\s*" + Pattern.quote(tag) + "\\s*>", "");
        return "<" + tag + ">\n" + safe + "\n</" + tag + ">";
    }
}
