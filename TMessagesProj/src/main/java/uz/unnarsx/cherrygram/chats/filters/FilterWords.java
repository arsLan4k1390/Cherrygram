package uz.unnarsx.cherrygram.chats.filters;

import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local, literal matcher. Returned ranges always index the original UTF-16 text, not its transliteration. */
final class FilterWords {
    interface Transliterator { String apply(String lower); }
    private static final Pattern TOKEN = Pattern.compile("\\(([^()]*)\\)|[^\\s\\p{Z},()]+");
    private final Set<String> needles = new LinkedHashSet<>();
    private final Transliterator translit;
    private final boolean wholeWord;

    FilterWords(String spec, boolean wholeWord, Transliterator translit) {
        this.translit = translit;
        this.wholeWord = wholeWord;
        Matcher matcher = TOKEN.matcher(spec);
        while (matcher.find()) {
            String word = matcher.group(1) == null ? matcher.group() : matcher.group(1).trim();
            StringBuilder folded = new StringBuilder();
            for (int i = 0; i < word.length();) {
                int cp = word.codePointAt(i);
                append(cp, folded);
                i += Character.charCount(cp);
            }
            if (folded.length() > 0) needles.add(folded.toString());
        }
    }

    private void append(int cp, StringBuilder out) {
        if (cp < 128) {
            out.append((char) Character.toLowerCase(cp));
        } else {
            String lower = new String(Character.toChars(cp)).toLowerCase(Locale.ROOT);
            out.append(translit == null ? lower : translit.apply(lower));
        }
    }

    private static boolean word(int cp) {
        return cp == '_' || Character.isLetterOrDigit(cp) || Character.getType(cp) == Character.NON_SPACING_MARK;
    }

    /** BitSet merges overlapping literals (e.g. aba in ababa); no regex is constructed from user text. */
    BitSet ranges(String text) {
        BitSet covered = new BitSet();
        if (needles.isEmpty() || text.isEmpty()) return covered;
        StringBuilder folded = new StringBuilder(text.length());
        int[] source = new int[text.length()];
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i), start = folded.length();
            append(cp, folded);
            if (folded.length() > source.length) source = java.util.Arrays.copyOf(source, Math.max(folded.length(), 2 * source.length));
            java.util.Arrays.fill(source, start, folded.length(), i);
            i += Character.charCount(cp);
        }
        String haystack = folded.toString();
        for (String needle : needles) {
            for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) {
                int last = i + needle.length() - 1;
                int begin = source[i], end = text.offsetByCodePoints(source[last], 1);
                if (wholeWord && ((i > 0 && source[i - 1] == begin) || (last + 1 < haystack.length() && source[last + 1] == source[last]) ||
                        (begin > 0 && word(text.codePointBefore(begin))) || (end < text.length() && word(text.codePointAt(end))))) continue;
                covered.set(begin, end);
            }
        }
        return covered;
    }
}
