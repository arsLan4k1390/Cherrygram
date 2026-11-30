/*
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 */

package ru.stuffygram.messenger.preferences.helpers;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Applies one LiquidGlass drawable to each row in a simple sectioned settings list. Neighboring rows stay square so their
 * backgrounds join into one card; only the first and last row inherit the section's rounded corners.
 */
public final class GlassSectionCards implements AutoCloseable {

    private final RecyclerListView listView;
    private final BlurredBackgroundDrawableViewFactory factory;
    private final BlurredBackgroundProvider colors;
    private final WeakHashMap<View, RowBackground> rowBackgrounds = new WeakHashMap<>();
    private final float[] cornerRadii = new float[8];

    private boolean updatePosted;
    private boolean closed;

    private final RecyclerView.AdapterDataObserver dataObserver = new RecyclerView.AdapterDataObserver() {
        @Override
        public void onChanged() {
            scheduleUpdate();
        }

        @Override
        public void onItemRangeChanged(int positionStart, int itemCount) {
            scheduleUpdate();
        }

        @Override
        public void onItemRangeChanged(int positionStart, int itemCount, @Nullable Object payload) {
            scheduleUpdate();
        }

        @Override
        public void onItemRangeInserted(int positionStart, int itemCount) {
            scheduleUpdate();
        }

        @Override
        public void onItemRangeRemoved(int positionStart, int itemCount) {
            scheduleUpdate();
        }

        @Override
        public void onItemRangeMoved(int fromPosition, int toPosition, int itemCount) {
            scheduleUpdate();
        }
    };

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            scheduleUpdate();
        }
    };

    private final RecyclerView.OnChildAttachStateChangeListener childAttachListener = new RecyclerView.OnChildAttachStateChangeListener() {
        @Override
        public void onChildViewAttachedToWindow(@NonNull View view) {
            scheduleUpdate();
        }

        @Override
        public void onChildViewDetachedFromWindow(@NonNull View view) {
            deactivate(view);
        }
    };

    private final View.OnLayoutChangeListener layoutChangeListener = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> scheduleUpdate();

    public GlassSectionCards(
            @NonNull RecyclerListView listView,
            @NonNull BlurredBackgroundDrawableViewFactory factory,
            @Nullable Theme.ResourcesProvider resourcesProvider
    ) {
        this.listView = listView;
        this.factory = factory;
        // Translucent tint over the heavily blurred source; keep rims and shadows off to avoid seams between rows.
        colors = BlurredBackgroundProviderImpl.preferenceSectionCard(resourcesProvider);

        final RecyclerView.Adapter<?> adapter = listView.getAdapter();
        if (adapter != null) {
            adapter.registerAdapterDataObserver(dataObserver);
        }
        listView.addOnScrollListener(scrollListener);
        listView.addOnChildAttachStateChangeListener(childAttachListener);
        listView.addOnLayoutChangeListener(layoutChangeListener);
        scheduleUpdate();
    }

    private void scheduleUpdate() {
        if (closed || updatePosted) {
            return;
        }
        updatePosted = true;
        listView.post(() -> {
            updatePosted = false;
            if (!closed) {
                updateAttachedRows();
            }
        });
    }

    private void updateAttachedRows() {
        for (int i = 0; i < listView.getChildCount(); i++) {
            final View row = listView.getChildAt(i);
            if (!listView.getSectionCornerRadii(row, cornerRadii)) {
                deactivate(row);
                continue;
            }

            RowBackground state = rowBackgrounds.get(row);
            if (state == null) {
                state = new RowBackground(factory.create(row, colors));
                rowBackgrounds.put(row, state);
            }
            installBackground(row, state);
            state.updateCornerRadii(cornerRadii);
        }
    }

    private static void installBackground(View row, RowBackground state) {
        final Drawable currentBackground = row.getBackground();
        if (currentBackground == state.composedBackground && state.composedBackground != null) {
            return;
        }

        // Cells can carry their own state background. Keep it above the glass layer rather than discarding it.
        state.originalBackground = currentBackground == state.glass ? null : currentBackground;
        state.composedBackground = state.originalBackground == null
                ? state.glass
                : new LayerDrawable(new Drawable[]{state.glass, state.originalBackground});
        row.setBackground(state.composedBackground);
    }

    private void deactivate(View row) {
        final RowBackground state = rowBackgrounds.get(row);
        if (state == null) {
            return;
        }
        if (state.composedBackground != null && row.getBackground() == state.composedBackground) {
            row.setBackground(state.originalBackground);
        } else {
            state.originalBackground = row.getBackground();
        }
        state.composedBackground = null;
        state.glass.setBounds(0, 0, 0, 0);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        final RecyclerView.Adapter<?> adapter = listView.getAdapter();
        if (adapter != null) {
            adapter.unregisterAdapterDataObserver(dataObserver);
        }
        listView.removeOnScrollListener(scrollListener);
        listView.removeOnChildAttachStateChangeListener(childAttachListener);
        listView.removeOnLayoutChangeListener(layoutChangeListener);

        for (Map.Entry<View, RowBackground> entry : rowBackgrounds.entrySet()) {
            final View row = entry.getKey();
            final RowBackground state = entry.getValue();
            if (row != null && row.getBackground() == state.composedBackground) {
                row.setBackground(state.originalBackground);
            }
            state.glass.setBounds(0, 0, 0, 0);
        }
        rowBackgrounds.clear();
    }

    private static final class RowBackground {
        final BlurredBackgroundDrawable glass;
        @Nullable Drawable originalBackground;
        @Nullable Drawable composedBackground;
        private float topLeftRadius = Float.NaN;
        private float topRightRadius = Float.NaN;
        private float bottomRightRadius = Float.NaN;
        private float bottomLeftRadius = Float.NaN;

        RowBackground(BlurredBackgroundDrawable glass) {
            this.glass = glass;
        }

        void updateCornerRadii(float[] radii) {
            final float topLeft = radii[0];
            final float topRight = radii[2];
            final float bottomRight = radii[4];
            final float bottomLeft = radii[6];
            if (topLeftRadius == topLeft && topRightRadius == topRight
                    && bottomRightRadius == bottomRight && bottomLeftRadius == bottomLeft) {
                return;
            }
            topLeftRadius = topLeft;
            topRightRadius = topRight;
            bottomRightRadius = bottomRight;
            bottomLeftRadius = bottomLeft;
            glass.setRadius(topLeft, topRight, bottomRight, bottomLeft);
        }
    }
}
