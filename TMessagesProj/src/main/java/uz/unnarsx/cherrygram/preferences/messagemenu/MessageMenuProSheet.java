/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.preferences.messagemenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BottomPagesView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.List;

import uz.unnarsx.cherrygram.chats.ui.AnimUtils;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.preferences.CherrygramPreferencesNavigator;

public class MessageMenuProSheet extends BottomSheet {

    public static final int PAGE_IOS = 0;
    public static final int PAGE_PRESS = 1;
    public static final int PAGE_COMPACT = 2;
    private static final int PAGES_COUNT = 3;

    private static final int SCENE_HEIGHT = 370;

    public interface Delegate {
        void onTry(int page);
    }

    private final BaseFragment fragment;
    private final Delegate delegate;
    private final ProScene[] scenes = new ProScene[PAGES_COUNT];
    private final ViewPager viewPager;
    private int currentPage;

    public static MessageMenuProSheet show(BaseFragment fragment, int page, Delegate delegate) {
        if (fragment == null || fragment.getParentActivity() == null) return null;
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("message_menu_pro_sheet");
        final MessageMenuProSheet sheet = new MessageMenuProSheet(fragment, page, delegate);
        fragment.showDialog(sheet);
        return sheet;
    }

    private MessageMenuProSheet(BaseFragment fragment, int startPage, Delegate delegate) {
        super(fragment.getParentActivity(), false, fragment.getResourceProvider());
        this.fragment = fragment;
        this.delegate = delegate;
        final Context context = fragment.getParentActivity();
        fixNavigationBar(Theme.getColor(Theme.key_dialogBackground, resourcesProvider));

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        viewPager = new ViewPager(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(SCENE_HEIGHT + 110), MeasureSpec.EXACTLY));
                int height = 0;
                for (int i = 0; i < getChildCount(); i++) {
                    final View child = getChildAt(i);
                    child.measure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                    height = Math.max(height, child.getMeasuredHeight());
                }
                if (height == 0) height = dp(SCENE_HEIGHT + 110);
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            }
        };
        viewPager.setOffscreenPageLimit(PAGES_COUNT);
        viewPager.setAdapter(new PagerAdapter() {
            @Override
            public int getCount() {
                return PAGES_COUNT;
            }

            @NonNull
            @Override
            public Object instantiateItem(@NonNull ViewGroup container, int position) {
                final View page = createPage(context, position);
                container.addView(page);
                return page;
            }

            @Override
            public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
                if (scenes[position] != null) scenes[position].stop();
                scenes[position] = null;
                container.removeView((View) object);
            }

            @Override
            public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
                return view == object;
            }
        });
        content.addView(viewPager, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 0));

        final BottomPagesView pages = new BottomPagesView(context, viewPager, PAGES_COUNT);
        pages.setColor(Theme.key_chats_unreadCounterMuted, Theme.key_chats_actionBackground);
        content.addView(pages, LayoutHelper.createLinear(11 * PAGES_COUNT, 5, Gravity.CENTER_HORIZONTAL, 0, 12, 0, 12));

        viewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                pages.setPageOffset(position, positionOffset);
            }

            @Override
            public void onPageSelected(int position) {
                currentPage = position;
                updateScenes();
            }

            @Override
            public void onPageScrollStateChanged(int state) {
            }
        });

        final ButtonWithCounterView supportButton = new ButtonWithCounterView(context, true, resourcesProvider).setRound();
        supportButton.setText(getString(R.string.CP_MsgMenuPro_Support), false);
        supportButton.setOnClickListener(v -> {
            dismiss();
            CherrygramPreferencesNavigator.INSTANCE.createDonate(fragment, !fragment.getConnectionsManager().isTestBackend());
        });
        content.addView(supportButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 0, 16, 0));

        if (delegate != null) {
            final ButtonWithCounterView tryButton = new ButtonWithCounterView(context, false, resourcesProvider).setRound();
            tryButton.setText(getString(R.string.CP_MsgMenuPro_Try), false);
            tryButton.setOnClickListener(v -> {
                final int page = currentPage;
                dismiss();
                delegate.onTry(page);
            });
            content.addView(tryButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 8, 16, 0));
        }
        final View bottomSpace = new View(context);
        content.addView(bottomSpace, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 12));

        final ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.addView(content);
        setCustomView(scrollView);

        currentPage = Math.max(0, Math.min(PAGES_COUNT - 1, startPage));
        viewPager.setCurrentItem(currentPage, false);
        pages.setCurrentPage(currentPage);
        viewPager.post(this::updateScenes);
    }

    private void updateScenes() {
        for (int i = 0; i < PAGES_COUNT; i++) {
            if (scenes[i] == null) continue;
            if (i == currentPage) {
                scenes[i].start();
            } else {
                scenes[i].stop();
            }
        }
    }

    @Override
    public void dismissInternal() {
        for (ProScene scene : scenes) {
            if (scene != null) scene.stop();
        }
        super.dismissInternal();
    }

    private View createPage(Context context, int position) {
        final LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);

        final ProScene scene = new ProScene(context, position);
        scenes[position] = scene;
        page.addView(scene, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, SCENE_HEIGHT, 16, 0, 16, 0));

        final TextView title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        title.setTypeface(AndroidUtilities.bold());
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        page.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 20, 24, 0));

        final TextView desc = new TextView(context);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        desc.setGravity(Gravity.CENTER);
        desc.setLineSpacing(dp(2), 1f);
        desc.setTextColor(Theme.getColor(Theme.key_dialogTextGray3, resourcesProvider));
        page.addView(desc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 28, 8, 28, 0));

        switch (position) {
            case PAGE_IOS -> {
                title.setText(getString(R.string.CP_BlurMessageMenu));
                desc.setText(getString(R.string.CP_MsgMenuPro_IosDesc));
            }
            case PAGE_PRESS -> {
                title.setText(getString(R.string.CP_MsgMenuPro_PressTitle));
                desc.setText(getString(R.string.CP_MsgMenuPro_PressDesc));
            }
            default -> {
                title.setText(getString(R.string.CP_MessageMenuCompactLayout));
                desc.setText(getString(R.string.CP_MsgMenuPro_CompactDesc));
            }
        }
        if (position == currentPage) scene.post(scene::start);
        return page;
    }

    @SuppressLint("ViewConstructor")
    private class ProScene extends FrameLayout {
        private static final float OPEN_RESPONSE = 0.42f, OPEN_DAMPING = 0.82f;
        private static final float CLOSE_RESPONSE = 0.32f, CLOSE_DAMPING = 1f;
        private static final float MENU_DELAY = 0.015f, REACTIONS_DELAY = 0.035f;
        private static final float STAGE_SCALE = 0.96f;

        private final int mode;
        private final SceneBackground background;
        private final View dim;
        private final LinearLayout stage;
        private final MessageMenuDemoViews.ReactionsBar reactions;
        private final MessageMenuDemoBubbleView bubble;
        private final MessageMenuDemoViews.Menu menu;
        private final FingerView finger;

        private final float closeDuration = AnimUtils.springDuration(CLOSE_RESPONSE, CLOSE_DAMPING) / 1000f;
        private ValueAnimator loop;
        private final int[] tmpLoc = new int[2], sceneLoc = new int[2];
        private int lastHighlighted = -1;
        private final List<MessageMenuItemsModel.CompactIcon> compactModel = MessageMenuItemsModel.buildShowcaseCompactRow();

        ProScene(Context context, int mode) {
            super(context);
            this.mode = mode;
            setClipToOutline(true);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(16));
                }
            });

            background = new SceneBackground(context);
            addView(background, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            dim = new View(context);
            dim.setBackground(new ColorDrawable(0xff000000));
            dim.setAlpha(0f);
            addView(dim, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            final FrameLayout stageHolder = new FrameLayout(context);
            stageHolder.setClipChildren(false);
            addView(stageHolder, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            stage = new LinearLayout(context);
            stage.setOrientation(LinearLayout.VERTICAL);
            stage.setClipChildren(false);
            stage.setScaleX(STAGE_SCALE);
            stage.setScaleY(STAGE_SCALE);
            stageHolder.addView(stage, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

            final boolean compact = mode == PAGE_COMPACT;
            reactions = new MessageMenuDemoViews.ReactionsBar(context, fragment.getCurrentAccount(), resourcesProvider);
            stage.addView(reactions, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 46, Gravity.RIGHT, 0, 0, 20, 6));

            bubble = new MessageMenuDemoBubbleView(context, getString(R.string.CP_MsgMenuPro_SceneMessage), resourcesProvider);
            bubble.setMaxBubbleWidth(dp(230));
            stage.addView(bubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.RIGHT, 0, 0, 20, 0));

            final List<MessageMenuItemsModel.DemoItem> items = MessageMenuItemsModel.buildShowcaseMenu(compact);
            menu = MessageMenuDemoViews.createMenu(context, fragment.getCurrentAccount(), items,
                    compact ? MessageMenuItemsModel.buildShowcaseCompactRow() : null, resourcesProvider, null);
            final LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            menuLp.gravity = Gravity.RIGHT;
            menuLp.rightMargin = dp(20) - menu.padding.right;
            menuLp.topMargin = dp(6) - menu.padding.top;
            stage.addView(menu.view, menuLp);

            finger = new FingerView(context);
            finger.setAlpha(0f);
            addView(finger, LayoutHelper.createFrame(56, 56, Gravity.LEFT | Gravity.TOP));

            applyOpen(mode == PAGE_COMPACT ? 1f : 0f, mode == PAGE_COMPACT ? 1f : 0f, mode == PAGE_COMPACT ? 1f : 0f, mode == PAGE_COMPACT ? 1f : 0f, 1f);
        }

        void start() {
            if (loop != null) return;
            final long total = mode == PAGE_IOS ? 4300 : mode == PAGE_PRESS ? 5200 : 900L * Math.max(1, menu.compactIcons.size());
            loop = ValueAnimator.ofFloat(0f, 1f);
            loop.setDuration(total);
            loop.setInterpolator(new LinearInterpolator());
            loop.setRepeatCount(ValueAnimator.INFINITE);
            loop.addUpdateListener(a -> frame((long) (a.getAnimatedFraction() * total)));
            loop.start();
        }

        void stop() {
            if (loop != null) {
                loop.cancel();
                loop = null;
            }
        }

        private void frame(long t) {
            switch (mode) {
                case PAGE_IOS -> tapCycle(t);
                case PAGE_PRESS -> pressCycle(t);
                default -> compactCycle(t);
            }
        }

        private void openCloseCycle(long t, long openAt, long closeAt, float bubbleScale) {
            if (t < openAt) {
                applyOpen(0, 0, 0, 0, bubbleScale);
            } else if (t < closeAt) {
                final float s = (t - openAt) / 1000f;
                applyOpen(
                        AnimUtils.spring(s, OPEN_RESPONSE, OPEN_DAMPING),
                        AnimUtils.spring(s - MENU_DELAY, OPEN_RESPONSE, OPEN_DAMPING),
                        AnimUtils.spring(s - REACTIONS_DELAY, OPEN_RESPONSE, OPEN_DAMPING),
                        smoothStep(s / 0.28f),
                        bubbleScale
                );
            } else {
                final float s = (t - closeAt) / 1000f;
                final float q = AnimUtils.spring(s, CLOSE_RESPONSE, CLOSE_DAMPING);
                final float fade = 1f - clamp01(s / (closeDuration * 0.45f));
                applyOpen(1f - q, fade, fade, 1f - clamp01(s / (closeDuration * 0.55f)), bubbleScale);
            }
        }

        private void tapCycle(long t) {
            final long touchAt = 550, releaseAt = 700, closeAt = 3300;
            openCloseCycle(t, releaseAt, closeAt, 1f);

            final float alpha = t < 350 ? 0f : t < touchAt ? (t - 350) / (float) (touchAt - 350) : t < releaseAt + 80 ? 1f : 1f - clamp01((t - releaseAt - 80) / 200f);
            finger.setAlpha(alpha);
            finger.setProgress(0f);
            finger.setPressedState(t >= touchAt && t < releaseAt + 80);
            final float[] c = centerOf(bubble);
            finger.setTranslationX(c[0] - dp(28));
            finger.setTranslationY(c[1] - dp(28));
        }

        private void pressCycle(long t) {
            final long pressStart = 650, openAt = pressStart + 320, slideStart = 1600, slideEnd = 2650, releaseAt = 3150, closeAt = 3300;

            final float bubbleScale;
            if (t < pressStart) {
                bubbleScale = 1f;
            } else if (t < openAt) {
                bubbleScale = lerp(1f, 0.94f, (t - pressStart) / 320f);
            } else {
                bubbleScale = lerp(0.94f, 1f, CubicBezierInterpolator.EASE_OUT_BACK.getInterpolation(clamp01((t - openAt) / 220f)));
            }
            openCloseCycle(t, openAt, closeAt, bubbleScale);

            final float fingerAlpha = t < 400 ? 0f : t < 600 ? (t - 400) / 200f : t < releaseAt ? 1f : 1f - clamp01((t - releaseAt) / 200f);
            finger.setAlpha(fingerAlpha);
            finger.setProgress(t < pressStart ? 0f : clamp01((t - pressStart) / 320f));
            finger.setPressedState(t >= pressStart && t < releaseAt);

            final View target = findCell(R.drawable.msg_pin);
            final float[] from = centerOf(bubble);
            final float[] to = target != null ? centerOf(target) : from;
            final float k = t < slideStart ? 0f : CubicBezierInterpolator.EASE_BOTH.getInterpolation(clamp01((t - slideStart) / (float) (slideEnd - slideStart)));
            final float fx = lerp(from[0], to[0], k);
            final float fy = lerp(from[1], to[1], k);
            finger.setTranslationX(fx - dp(28));
            finger.setTranslationY(fy - dp(28));

            final boolean dragging = t > openAt + 250 && t < releaseAt;
            for (View cell : menu.cells) {
                MessageMenuDemoViews.setHovered(cell, dragging && contains(cell, fy), resourcesProvider);
            }

            if (target != null && t >= releaseAt && lastHighlighted != 1) {
                lastHighlighted = 1;
                MessageMenuDemoViews.setHovered(target, false, resourcesProvider);
                MessageMenuDemoViews.flash(target, resourcesProvider);
            } else if (t < releaseAt) {
                lastHighlighted = -1;
            }
        }

        private View findCell(int iconRes) {
            for (View cell : menu.cells) {
                if (cell.getTag() instanceof MessageMenuItemsModel.DemoItem item && item.iconRes == iconRes) return cell;
            }
            return menu.cells.isEmpty() ? null : menu.cells.get(menu.cells.size() - 1);
        }

        private boolean contains(View cell, float y) {
            getLocationInWindow(sceneLoc);
            cell.getLocationInWindow(tmpLoc);
            final float top = tmpLoc[1] - sceneLoc[1];
            final float height = cell.getHeight() * STAGE_SCALE * menu.view.getScaleY();
            return y >= top && y < top + height;
        }

        private void compactCycle(long t) {
            applyOpen(1f, 1f, 1f, 1f, 1f);
            final List<View> icons = menu.compactIcons;
            if (icons.isEmpty()) return;
            final int slot = (int) (t / 900) % icons.size();
            final float local = (t % 900) / 900f;
            final boolean hold = slot < compactModel.size() && compactModel.get(slot).withDot;

            final View prev = icons.get((slot - 1 + icons.size()) % icons.size());
            final View cur = icons.get(slot);
            final float[] a = centerOf(prev);
            final float[] b = centerOf(cur);
            final float k = CubicBezierInterpolator.EASE_BOTH.getInterpolation(clamp01(local / 0.3f));
            finger.setTranslationX(lerp(a[0], b[0], k) - dp(28));
            finger.setTranslationY(lerp(a[1], b[1], k) - dp(28));
            finger.setAlpha(1f);
            finger.setPressedState(local > 0.3f && local < 0.9f);
            finger.setProgress(hold ? clamp01((local - 0.3f) / 0.45f) : 0f);

            for (int i = 0; i < icons.size(); i++) {
                final float bump = i == slot && local > 0.3f ? (float) Math.sin(Math.PI * clamp01((local - 0.3f) / 0.6f)) : 0f;
                icons.get(i).setScaleX(1f + 0.15f * bump);
                icons.get(i).setScaleY(1f + 0.15f * bump);
            }
        }

        private float[] centerOf(View v) {
            getLocationInWindow(sceneLoc);
            v.getLocationInWindow(tmpLoc);
            final float sx = STAGE_SCALE * v.getScaleX(), sy = STAGE_SCALE * v.getScaleY();
            return new float[]{tmpLoc[0] - sceneLoc[0] + v.getWidth() * sx / 2f, tmpLoc[1] - sceneLoc[1] + v.getHeight() * sy / 2f};
        }

        private void applyOpen(float travel, float menuP, float reactionsP, float blur, float bubbleScale) {
            stage.setTranslationY(dp(38) * (1f - travel));

            reactions.setPivotX(reactions.getWidth() - dp(20));
            reactions.setPivotY(reactions.getHeight());
            final float rs = lerp(0.4f, 1f, reactionsP);
            reactions.setScaleX(rs);
            reactions.setScaleY(rs);
            reactions.setAlpha(clamp01(reactionsP));

            final View m = menu.view;
            m.setPivotX(m.getWidth() - menu.padding.right - dp(20));
            m.setPivotY(menu.padding.top);
            final float ms = lerp(0.45f, 1f, menuP);
            m.setScaleX(ms);
            m.setScaleY(ms);
            m.setAlpha(clamp01(menuP));

            bubble.setPivotX(bubble.getWidth());
            bubble.setPivotY(bubble.getHeight());
            bubble.setScaleX(bubbleScale);
            bubble.setScaleY(bubbleScale);

            dim.setAlpha(0.12f * clamp01(blur));
            background.setBlur(clamp01(blur));
        }
    }

    private class SceneBackground extends View {
        private final Paint fallback = new Paint();
        private final Paint inPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float blur = -1f;

        SceneBackground(Context context) {
            super(context);
        }

        void setBlur(float blur) {
            if (Math.abs(this.blur - blur) < 0.01f) return;
            this.blur = blur;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                final float r = dp(12) * blur;
                setRenderEffect(r >= 1f ? RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP) : null);
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            rect.set(0, 0, getWidth(), getHeight());
            MessageMenuPreviewCell.drawWallpaper(canvas, rect, resourcesProvider, fallback);

            inPaint.setColor(Theme.getColor(Theme.key_chat_inBubble, resourcesProvider));
            outPaint.setColor(Theme.getColor(Theme.key_chat_outBubble, resourcesProvider));
            final float r = dp(14);
            rect.set(dp(14), dp(18), dp(14) + getWidth() * 0.46f, dp(18) + dp(34));
            canvas.drawRoundRect(rect, r, r, inPaint);
            rect.set(dp(14), dp(58), dp(14) + getWidth() * 0.34f, dp(58) + dp(34));
            canvas.drawRoundRect(rect, r, r, inPaint);
            rect.set(getWidth() - dp(14) - getWidth() * 0.3f, getHeight() - dp(48), getWidth() - dp(14), getHeight() - dp(14));
            canvas.drawRoundRect(rect, r, r, outPaint);
        }
    }

    private static class FingerView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arc = new RectF();
        private float progress;
        private boolean pressed;

        FingerView(Context context) {
            super(context);
            fill.setColor(0x66ffffff);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(dp(1.5f));
            stroke.setColor(0xccffffff);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(3));
            ring.setStrokeCap(Paint.Cap.ROUND);
            ring.setColor(0xffffffff);
        }

        void setProgress(float progress) {
            if (this.progress != progress) {
                this.progress = progress;
                invalidate();
            }
        }

        void setPressedState(boolean pressed) {
            if (this.pressed != pressed) {
                this.pressed = pressed;
                invalidate();
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final float cx = getWidth() / 2f, cy = getHeight() / 2f;
            final float radius = pressed ? dp(15) : dp(18);
            canvas.drawCircle(cx, cy, radius, fill);
            canvas.drawCircle(cx, cy, radius, stroke);
            if (progress > 0f) {
                arc.set(cx - dp(23), cy - dp(23), cx + dp(23), cy + dp(23));
                canvas.drawArc(arc, -90, 360 * progress, false, ring);
            }
        }
    }

    private static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float smoothStep(float x) {
        x = clamp01(x);
        return x * x * (3f - 2f * x);
    }

}