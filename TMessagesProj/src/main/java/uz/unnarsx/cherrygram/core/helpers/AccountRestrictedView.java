/*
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

package uz.unnarsx.cherrygram.core.helpers;

import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.TermsOfServiceView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;
import java.util.List;

import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.misc.Constants;

public class AccountRestrictedView extends FrameLayout {

    public static long restrictedUserId;

    private static final int ACCENT_TOP = 0xFFFF6A6A;
    private static final int ACCENT_BOTTOM = 0xFFD9304A;

    private static final int PANEL_PADDING_BOTTOM_DP = 32;
    private static final String OFFICIAL_TELEGRAM_PACKAGE = "org.telegram.messenger";

    private final LockBadgeView badgeView;
    private final TextView idValueView;
    private final LinearLayout bottomPanel;
    private long userId;

    @SuppressLint("ClickableViewAccessibility")
    public AccountRestrictedView(Context context) {
        super(context);
        ThemeBind.backgroundColor(this, Theme.key_windowBackgroundWhite);
        setClickable(true);
        setFocusable(true);

        final LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        addView(root, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        badgeView = new LockBadgeView(context);
        content.addView(badgeView, LayoutHelper.createLinear(140, 140, Gravity.CENTER_HORIZONTAL, 0, 36, 0, 0));

        final TextView titleView = createText(context, Theme.key_windowBackgroundWhiteBlackText, 22);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setText(getString(R.string.CG_AccRestricted_Title));
        content.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 12, 0, 0));

        final TextView descView = createText(context, Theme.key_windowBackgroundWhiteGrayText, 15);
        ThemeBind.linkTextColor(descView, Theme.key_windowBackgroundWhiteLinkText);
        descView.setMovementMethod(new AndroidUtilities.LinkMovementMethodMy());
        descView.setHighlightColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteLinkText), 0.2f));
        descView.setText(AndroidUtilities.replaceSingleTag(
                getString(R.string.CG_AccRestricted_Text),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                this::openTerms
        ));
        content.addView(descView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 10, 0, 0));

        idValueView = createText(context, Theme.key_windowBackgroundWhiteBlackText, 17);
        idValueView.setGravity(Gravity.START);
        idValueView.setTypeface(AndroidUtilities.bold());
        content.addView(createIdCard(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 24, 0, 0));

        final TextView appealView = createText(context, Theme.key_windowBackgroundWhiteGrayText, 14);
        appealView.setText(getString(R.string.CG_AccRestricted_Appeal));
        content.addView(appealView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 16));

        final ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(OVER_SCROLL_NEVER);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(AndroidUtilities.dp(28), AndroidUtilities.statusBarHeight, AndroidUtilities.dp(28), 0);
        scrollView.addView(content, new LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(scrollView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        final View lineView = new View(context);
        ThemeBind.backgroundColor(lineView, Theme.key_divider);
        root.addView(lineView, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 1));

        bottomPanel = new LinearLayout(context);
        bottomPanel.setOrientation(LinearLayout.VERTICAL);
        root.addView(bottomPanel, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        final ButtonWithCounterView contactButton = new ButtonWithCounterView(context, null);
        contactButton.setRoundRadius(12);
        contactButton.setText(getString(R.string.SendMessageLocation), false);
        contactButton.setOnClickListener(v -> contactDeveloper());
        bottomPanel.addView(contactButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        final TextView hintView = createText(context, Theme.key_windowBackgroundWhiteGrayText, 13);
        hintView.setText(getString(R.string.CG_AccRestricted_Hint));
        bottomPanel.addView(hintView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 8, 12, 8, 0));

        updateBottomInset(AndroidUtilities.navigationBarHeight);
    }

    private static TextView createText(Context context, int colorKey, int sizeDp) {
        final TextView textView = new TextView(context);
        ThemeBind.textColor(textView, colorKey);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
        textView.setGravity(Gravity.CENTER);
        textView.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
        return textView;
    }

    private View createIdCard(Context context) {
        final LinearLayout idCard = new LinearLayout(context);
        idCard.setOrientation(LinearLayout.HORIZONTAL);
        idCard.setGravity(Gravity.CENTER_VERTICAL);
        idCard.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        idCard.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                AndroidUtilities.dp(14),
                Theme.getColor(Theme.key_windowBackgroundGray),
                Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.15f)
        ));

        final LinearLayout idTexts = new LinearLayout(context);
        idTexts.setOrientation(LinearLayout.VERTICAL);

        final TextView idLabel = createText(context, Theme.key_windowBackgroundWhiteGrayText, 13);
        idLabel.setGravity(Gravity.START);
        idLabel.setText(getString(R.string.Account) + " ID");
        idTexts.addView(idLabel, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        idTexts.addView(idValueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        idCard.addView(idTexts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        final ImageView copyView = new ImageView(context);
        copyView.setScaleType(ImageView.ScaleType.CENTER);
        copyView.setImageResource(R.drawable.msg_copy);
        copyView.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon), PorterDuff.Mode.SRC_IN));
        idCard.addView(copyView, LayoutHelper.createLinear(36, 36));

        idCard.setOnClickListener(v -> {
            copyId();
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        });
        return idCard;
    }

    private void updateBottomInset(int navBarHeight) {
        bottomPanel.setPadding(
                AndroidUtilities.dp(16), AndroidUtilities.dp(16),
                AndroidUtilities.dp(16), AndroidUtilities.dp(PANEL_PADDING_BOTTOM_DP) + Math.max(0, navBarHeight)
        );
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        updateBottomInset(insets.getSystemWindowInsetBottom());
        return super.onApplyWindowInsets(insets);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getRootWindowInsets() != null) {
            updateBottomInset(getRootWindowInsets().getSystemWindowInsetBottom());
        }
    }

    public void show(long userId) {
        this.userId = userId;
        restrictedUserId = userId;
        idValueView.setText(String.valueOf(userId));
        if (getVisibility() != VISIBLE) {
            setVisibility(VISIBLE);
        }
        badgeView.playAppear();
    }

    public long getUserId() {
        return userId;
    }

    private void copyId() {
        AndroidUtilities.addToClipboard(String.valueOf(userId));
    }

    private void openTerms() {
        if (!startExternal(Uri.parse(Constants.CG_DONATIONS_AND_TERMS_URL))) {
            AndroidUtilities.addToClipboard(Constants.CG_DONATIONS_AND_TERMS_URL);
            Toast.makeText(getContext(), Constants.CG_DONATIONS_AND_TERMS_URL, Toast.LENGTH_LONG).show();
        }
    }

    private void contactDeveloper() {
        copyId();
        final Context context = getContext();
        final Intent official = PopupHelper.findOfficialTelegram(context, "tg://resolve?domain=" + Constants.CG_OWNER_USERNAME);
        if (official != null) {
            try {
                official.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(official);
                return;
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        openStore();
    }

    private void openStore() {
        try {
            final Intent market = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + OFFICIAL_TELEGRAM_PACKAGE));
            market.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(market);
        } catch (Exception e) {
            startExternal(Uri.parse("https://play.google.com/store/apps/details?id=" + OFFICIAL_TELEGRAM_PACKAGE));
        }
    }

    private boolean startExternal(Uri uri) {
        final Context context = getContext();
        try {
            final Intent base = new Intent(Intent.ACTION_VIEW, uri);
            final List<Intent> targets = new ArrayList<>();
            final List<ResolveInfo> infos = context.getPackageManager().queryIntentActivities(base, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo info : infos) {
                if (info.activityInfo == null || isOwnPackage(context, info.activityInfo.packageName)) {
                    continue;
                }
                final Intent target = new Intent(Intent.ACTION_VIEW, uri);
                target.setComponent(new ComponentName(info.activityInfo.packageName, info.activityInfo.name));
                target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                targets.add(target);
            }

            if (targets.size() == 1) {
                context.startActivity(targets.get(0));
                return true;
            }
            if (targets.size() > 1) {
                final Intent chooser = Intent.createChooser(targets.remove(0), null);
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, targets.toArray(new Intent[0]));
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(chooser);
                return true;
            }

            if ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) {
                final Intent chooser = Intent.createChooser(base, null);
                chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new ComponentName[]{
                        new ComponentName(context, LaunchActivity.class)
                });
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(chooser);
                return true;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return false;
    }

    private static boolean isOwnPackage(Context context, String pkg) {
        return pkg == null || pkg.equals(context.getPackageName()) || pkg.startsWith(Constants.PACKAGE_NAME);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        super.onTouchEvent(event);
        return true;
    }

    private static class LockBadgeView extends View {
        private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shacklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint holePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();

        private long appearStart = -1;
        private final long startTime = SystemClock.elapsedRealtime();

        LockBadgeView(Context context) {
            super(context);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(AndroidUtilities.dp(2));
            ringPaint.setColor(ACCENT_BOTTOM);
            whitePaint.setColor(0xffffffff);
            shacklePaint.setColor(0xffffffff);
            shacklePaint.setStyle(Paint.Style.STROKE);
            shacklePaint.setStrokeCap(Paint.Cap.ROUND);
            shacklePaint.setStrokeWidth(AndroidUtilities.dp(5));
            holePaint.setColor(ACCENT_BOTTOM);
        }

        void playAppear() {
            appearStart = SystemClock.elapsedRealtime();
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float r = AndroidUtilities.dp(44);
            circlePaint.setShader(new LinearGradient(w / 2f - r, h / 2f - r, w / 2f + r, h / 2f + r, ACCENT_TOP, ACCENT_BOTTOM, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final float cx = getWidth() / 2f;
            final float cy = getHeight() / 2f;
            final float r = AndroidUtilities.dp(44);
            final long now = SystemClock.elapsedRealtime();

            float scale = 1f;
            if (appearStart > 0) {
                float t = Math.min(1f, (now - appearStart) / 450f);
                scale = 0.6f + 0.4f * CubicBezierInterpolator.EASE_OUT_BACK.getInterpolation(t);
            }

            final float period = 2200f;
            for (int i = 0; i < 2; i++) {
                float p = ((now - startTime + i * period / 2f) % period) / period;
                float ringR = r + AndroidUtilities.dp(26) * p;
                ringPaint.setAlpha((int) (110 * (1f - p)));
                canvas.drawCircle(cx, cy, ringR * scale, ringPaint);
            }

            canvas.save();
            canvas.scale(scale, scale, cx, cy);

            canvas.drawCircle(cx, cy, r, circlePaint);

            final float bw = AndroidUtilities.dp(34);
            final float bh = AndroidUtilities.dp(26);
            final float bodyTop = cy - AndroidUtilities.dp(2);
            rect.set(cx - bw / 2f, bodyTop, cx + bw / 2f, bodyTop + bh);
            canvas.drawRoundRect(rect, AndroidUtilities.dp(6), AndroidUtilities.dp(6), whitePaint);

            final float sr = AndroidUtilities.dp(10);
            final float shackleBase = bodyTop + AndroidUtilities.dp(1);
            final float arcCenterY = bodyTop - AndroidUtilities.dp(7);
            path.reset();
            path.moveTo(cx - sr, shackleBase);
            path.lineTo(cx - sr, arcCenterY);
            rect.set(cx - sr, arcCenterY - sr, cx + sr, arcCenterY + sr);
            path.arcTo(rect, 180, 180, false);
            path.lineTo(cx + sr, shackleBase);
            canvas.drawPath(path, shacklePaint);

            final float holeCy = bodyTop + bh / 2f - AndroidUtilities.dp(2);
            canvas.drawCircle(cx, holeCy, AndroidUtilities.dp(4), holePaint);
            rect.set(cx - AndroidUtilities.dp(1.6f), holeCy, cx + AndroidUtilities.dp(1.6f), holeCy + AndroidUtilities.dp(8));
            canvas.drawRoundRect(rect, AndroidUtilities.dp(1.6f), AndroidUtilities.dp(1.6f), holePaint);

            canvas.restore();

            if (isAttachedToWindow() && getVisibility() == VISIBLE) {
                invalidate();
            }
        }
    }

}