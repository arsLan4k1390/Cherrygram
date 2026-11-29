package uz.unnarsx.cherrygram;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import uz.unnarsx.cherrygram.chats.ui.MessageMenuCompactView;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class LocalDesignTest {
    @Test public void bothApplicationPalettesAreSelectable() {
        Theme.ThemeInfo light = Theme.getTheme("Cherry Blossom"), dark = Theme.getTheme("Black Cherry");
        assertNotNull(light);
        assertNotNull(dark);
        assertFalse(light.isDark());
        assertTrue(dark.isDark());
        assertEquals(0xfffbd3e2, Theme.getThemeFileValues(null, light.assetName, null).get(Theme.key_chat_outBubble));
        assertEquals(0xff713650, Theme.getThemeFileValues(null, dark.assetName, null).get(Theme.key_chat_outBubble));
    }

    @Test public void compactMenuUsesTheOriginalActionAndKeepsDetailRows() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            MessageMenuCompactView menu = new MessageMenuCompactView(context);
            ActionBarMenuSubItem cell = new ActionBarMenuSubItem(context, false, false, null);
            AtomicInteger clicks = new AtomicInteger();
            cell.setOnClickListener(v -> clicks.incrementAndGet());
            assertEquals(0, menu.getChildCount());
            assertTrue(menu.accepts(ChatActivity.OPTION_REPLY, cell));
            assertFalse(menu.accepts(ChatActivity.OPTION_SAVE_TO_GALLERY, cell));
            menu.addAction(cell, "Reply");
            assertEquals(1, menu.getChildCount());
            assertEquals("Reply", cell.getContentDescription());
            cell.performClick();
            assertEquals(1, clicks.get());
            cell.setSubtext("Keep the time limit visible");
            assertFalse(menu.accepts(ChatActivity.OPTION_DELETE, cell));
        });
    }
}
