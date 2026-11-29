package uz.unnarsx.cherrygram.chats.filters;

import org.junit.Test;
import java.util.BitSet;
import static org.junit.Assert.*;

public class FilterWordsTest {
    private static String mark(FilterWords words, String text) {
        BitSet bits = words.ranges(text);
        StringBuilder result = new StringBuilder(text);
        for (int i = bits.nextSetBit(0); i >= 0; i = bits.nextSetBit(i + 1)) result.setCharAt(i, '*');
        return result.toString();
    }

    @Test public void literalsPhrasesAndOverlappingMatches() {
        FilterWords w = new FilterWords("a+b, ABA\n(два слова)", false, null);
        assertEquals("*** ********* ***** aaab два", mark(w, "a+b ДВА СЛОВА ababa aaab два"));
        assertEquals("😀 unchanged", mark(new FilterWords(" , ()", false, null), "😀 unchanged"));
    }

    @Test public void exactMatchesRespectUnicodeWordBoundaries() {
        FilterWords w = new FilterWords("кот", true, null);
        assertEquals("😀*** котик скот _кот кот2,***!", mark(w, "😀КОТ котик скот _кот кот2,кот!"));
    }

    @Test public void transliterationMapsBackToOriginalUtf16() {
        FilterWords.Transliterator translit = s -> s.replace("ш", "sh").replace("к", "k").replace("и", "i");
        assertEquals("😀** ****s", mark(new FilterWords("шк, shki", false, translit), "😀ШК SHKIs"));
        assertEquals("😀** SHIи!", mark(new FilterWords("shi", true, translit), "😀ши SHIи!"));
        assertEquals("ш", mark(new FilterWords("s", true, translit), "ш"));
        assertEquals("**", mark(new FilterWords("😀", true, null), "😀"));
    }
}
