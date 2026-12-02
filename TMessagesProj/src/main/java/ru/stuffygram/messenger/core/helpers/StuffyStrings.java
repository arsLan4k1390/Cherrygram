package ru.stuffygram.messenger.core.helpers;

import java.util.HashMap;
import java.util.Locale;

/**
 * Stuffygram: свои варианты официальных строк Telegram. Облачные переводы имеют приоритет над ресурсами,
 * поэтому переопределения подмешиваются в самую приоритетную таблицу — см. {@code LocaleController.mergeCherryStrings}.
 */
public final class StuffyStrings {

    private StuffyStrings() {}

    public static HashMap<String, String> forLocale(Locale locale) {
        final HashMap<String, String> map = new HashMap<>();
        if (locale == null || !"ru".equals(locale.getLanguage())) {
            return map;
        }
        // «Сохранить в галерею» → «Сохранить фото»
        map.put("SaveToGallery", "Сохранить фото");
        // «Вы отправили подарок стоимостью N звезд» → «Вы отправили подарок за N звезд»
        map.put("ActionGiftOutbound", "Вы отправили подарок за **un2**");
        // «N отправил(а) Вам подарок стоимостью N звезд» → «... подарок за N звезд»
        map.put("ActionGiftInbound", "un1 отправил(а) Вам подарок за **un2**");
        return map;
    }
}
