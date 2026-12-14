/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.R;
import org.telegram.messenger.SeverCrystalSettings;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SeverCrystalSurfaceDrawable;
import org.telegram.ui.Components.SeverCrystalPalette;

/** An honest, on-device catalog for Sever decorations and themes. */
public class SeverStoreActivity extends BaseFragment {
    private static final int CATEGORY_FRAMES = 0;
    private static final int CATEGORY_BANNERS = 1;
    private static final int CATEGORY_NICKNAMES = 2;
    private static final int CATEGORY_EFFECTS = 3;
    private static final int CATEGORY_MUSIC = 4;
    private static final int CATEGORY_BADGES = 5;
    private static final int CATEGORY_THEMES = 6;
    private static final int CATEGORY_COUNT = 7;

    private static final int[] CATEGORY_LABELS = {
            R.string.SeverStoreFrames, R.string.SeverStoreBanners, R.string.SeverStoreNicknames,
            R.string.SeverStoreEffects, R.string.SeverStoreMusic, R.string.SeverStoreBadges,
            R.string.SeverStoreThemes
    };

    private static final int[][] OPTION_LABELS = {
            {R.string.SeverFrameCrystal, R.string.SeverFrameFrost, R.string.SeverFramePrism},
            {R.string.SeverBannerGlacier, R.string.SeverBannerAurora},
            {R.string.SeverNicknameDefault, R.string.SeverNicknameIce, R.string.SeverNicknamePlatinum},
            {R.string.SeverEffectNone, R.string.SeverEffectFrost, R.string.SeverEffectPrism}, {}, {},
            {R.string.SeverThemeCrystal, R.string.SeverThemeMidnight, R.string.SeverThemeArctic}
    };

    private static final int[][] OPTION_DESCRIPTIONS = {
            {R.string.SeverFrameCrystalInfo, R.string.SeverFrameFrostInfo, R.string.SeverFramePrismInfo},
            {R.string.SeverBannerGlacierInfo, R.string.SeverBannerAuroraInfo},
            {R.string.SeverNicknameDefaultInfo, R.string.SeverNicknameIceInfo, R.string.SeverNicknamePlatinumInfo},
            {R.string.SeverEffectNoneInfo, R.string.SeverEffectFrostInfo, R.string.SeverEffectPrismInfo}, {}, {},
            {R.string.SeverThemeCrystalInfo, R.string.SeverThemeMidnightInfo, R.string.SeverThemeArcticInfo}
    };

    private int category = CATEGORY_FRAMES;
    private int[] selectedOptions = new int[CATEGORY_COUNT];
    private LinearLayout chipsContainer;
    private LinearLayout optionsContainer;
    private CrystalPreviewView previewView;
    private TextView titleView;
    private TextView detailView;
    private TextView applyButton;
    private TextView availabilityView;
    private TextView localNoteView;

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.SeverStoreTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
        ScrollView scrollView = new ScrollView(context);
        scrollView.setClipToPadding(false);
        scrollView.setFillViewport(true);
        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(30));
        scrollView.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView eyebrow = createText(context, getString(R.string.SeverStoreEyebrow), 11, 0xFF9DB9D3, true);
        eyebrow.setLetterSpacing(0.13f);
        content.addView(eyebrow, linearParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 9));

        titleView = createText(context, "", 25, getThemedColor(Theme.key_windowBackgroundWhiteBlackText), true);
        content.addView(titleView, linearParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 3));
        detailView = createText(context, "", 14, getThemedColor(Theme.key_windowBackgroundWhiteGrayText2), false);
        content.addView(detailView, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 15));

        FrameLayout previewFrame = new FrameLayout(context);
        previewFrame.setBackground(new SeverCrystalSurfaceDrawable(dp(26)));
        CrystalAvatarPreview avatarPreview = new CrystalAvatarPreview(context);
        TLRPC.User currentUser = UserConfig.getInstance(UserConfig.selectedAccount).getCurrentUser();
        if (currentUser != null) {
            avatarPreview.hasProfileData = true;
            avatarPreview.setForUserOrChat(currentUser, new AvatarDrawable(currentUser));
            avatarPreview.setContentDescription(getString(R.string.AccDescrProfilePicture));
        }
        previewView = new CrystalPreviewView(context, previewFrame, avatarPreview);
        previewFrame.addView(previewView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        previewFrame.addView(avatarPreview, new FrameLayout.LayoutParams(dp(92), dp(92)));
        content.addView(previewFrame, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, 204, 0, 0, 0, 18));

        HorizontalScrollView categoryScroll = new HorizontalScrollView(context);
        categoryScroll.setHorizontalScrollBarEnabled(false);
        chipsContainer = new LinearLayout(context);
        chipsContainer.setOrientation(LinearLayout.HORIZONTAL);
        categoryScroll.addView(chipsContainer, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(categoryScroll, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, 42, 0, 0, 0, 12));

        optionsContainer = new LinearLayout(context);
        optionsContainer.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView optionsScroll = new HorizontalScrollView(context);
        optionsScroll.setHorizontalScrollBarEnabled(false);
        optionsScroll.addView(optionsContainer, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(optionsScroll, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, 134, 0, 0, 0, 12));

        availabilityView = createText(context, "", 13, getThemedColor(Theme.key_windowBackgroundWhiteGrayText2), false);
        availabilityView.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(availabilityView, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));

        applyButton = createText(context, "", 15, 0xFF101720, true);
        applyButton.setGravity(Gravity.CENTER);
        applyButton.setBackground(pillBackground(0xFFD4E7F8, 0xFFADC9E2, 0xFFFFFFFF));
        if (Build.VERSION.SDK_INT >= 23) applyButton.setForeground(Theme.createSelectorDrawable(0x22FFFFFF, 1));
        applyButton.setOnClickListener(v -> applySelection());
        content.addView(applyButton, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, 52, 0, 0, 0, 11));

        localNoteView = createText(context, getString(R.string.SeverStoreLocalNote), 12, getThemedColor(Theme.key_windowBackgroundWhiteGrayText3), false);
        localNoteView.setGravity(Gravity.CENTER);
        content.addView(localNoteView, linearParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));

        loadSelectedOptions();
        renderCategories(context);
        renderCategory();
        fragmentView = root;
        return fragmentView;
    }

    private void loadSelectedOptions() {
        selectedOptions[CATEGORY_FRAMES] = SeverCrystalSettings.getFrameStyle();
        selectedOptions[CATEGORY_BANNERS] = SeverCrystalSettings.getBannerStyle();
        selectedOptions[CATEGORY_NICKNAMES] = SeverCrystalSettings.getNicknameStyle();
        selectedOptions[CATEGORY_EFFECTS] = SeverCrystalSettings.getEffectStyle();
        selectedOptions[CATEGORY_THEMES] = 0;
        if (Theme.getActiveTheme() != null) {
            String key = Theme.getActiveTheme().getKey();
            selectedOptions[CATEGORY_THEMES] = "Dark Blue".equals(key) ? 1 : "Arctic Blue".equals(key) ? 2 : 0;
        }
    }

    private void renderCategories(Context context) {
        chipsContainer.removeAllViews();
        for (int i = 0; i < CATEGORY_COUNT; i++) {
            final int item = i;
            TextView chip = createText(context, getString(CATEGORY_LABELS[i]), 13, i == category ? 0xFF111923 : getThemedColor(Theme.key_windowBackgroundWhiteBlackText), i == category);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(15), 0, dp(15), 0);
            chip.setBackground(pillBackground(i == category ? 0xFFD7E9F8 : 0x261C2835, i == category ? 0xFFABC7E0 : 0x66879DB3, 0xFFF1F8FF));
            chip.setOnClickListener(v -> {
                if (category != item) {
                    category = item;
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
                    renderCategories(context);
                    renderCategory();
                    previewView.animatePreviewChange();
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            params.rightMargin = dp(8);
            chipsContainer.addView(chip, params);
        }
    }

    private void renderCategory() {
        int[] labels = OPTION_LABELS[category];
        int[] descriptions = OPTION_DESCRIPTIONS[category];
        boolean available = labels.length > 0;
        if (available) {
            selectedOptions[category] = Math.max(0, Math.min(selectedOptions[category], labels.length - 1));
            titleView.setText(getString(labels[selectedOptions[category]]));
            detailView.setText(getString(descriptions[selectedOptions[category]]));
        } else {
            titleView.setText(getString(CATEGORY_LABELS[category]));
            detailView.setText(getString(R.string.SeverStoreComingSoon));
        }
        previewView.setPreview(category, selectedOptions[category]);
        renderOptions(labels, descriptions);
        availabilityView.setText(available ? getString(R.string.SeverStoreAvailableLocally) : getString(category == CATEGORY_BADGES ? R.string.SeverStoreBadgesUnavailable : R.string.SeverStoreServiceUnavailable));
        applyButton.setText(getString(available ? R.string.SeverStoreApply : R.string.SeverStoreUnavailable));
        applyButton.setEnabled(available);
        applyButton.setAlpha(available ? 1f : .45f);
    }

    private void renderOptions(int[] labels, int[] descriptions) {
        Context context = getContext();
        optionsContainer.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            final int item = i;
            boolean selected = i == selectedOptions[category];
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(11), dp(10), dp(11), dp(10));
            card.setBackground(pillBackground(selected ? 0x80273444 : 0x5418212C, selected ? 0xB9BAD6F0 : 0x447F98B2, 0xFFEEF7FF));

            CrystalItemIconView icon = new CrystalItemIconView(context, category, i, selected);
            card.addView(icon, linearParams(42, 39, 0, 0, 0, 6));
            TextView name = createText(context, getString(labels[i]), 13, getThemedColor(Theme.key_windowBackgroundWhiteBlackText), true);
            card.addView(name, linearParams(112, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 2));
            TextView info = createText(context, getString(descriptions[i]), 11, getThemedColor(Theme.key_windowBackgroundWhiteGrayText2), false);
            card.addView(info, linearParams(112, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            card.setOnClickListener(v -> {
                selectedOptions[category] = item;
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
                renderCategory();
                previewView.animatePreviewChange();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(140), dp(122));
            params.rightMargin = dp(9);
            optionsContainer.addView(card, params);
        }
    }

    /** Small original vector marks used throughout the Sever Store option cards. */
    private final class CrystalItemIconView extends View {
        private final int type;
        private final int option;
        private final boolean selected;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private Shader frameShader;

        CrystalItemIconView(Context context, int type, int option, boolean selected) {
            super(context);
            this.type = type;
            this.option = option;
            this.selected = selected;
            fill.setStyle(Paint.Style.FILL);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setStrokeJoin(Paint.Join.ROUND);
            line.setStrokeWidth(dp(1.7f));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            if (type != CATEGORY_FRAMES) {
                frameShader = null;
                return;
            }
            frameShader = new android.graphics.SweepGradient(width / 2f, height / 2f,
                    option == 1
                            ? new int[]{0xFFEAF7FF, 0xFF7098B8, 0xFFD8EEFF, 0xFFEAF7FF}
                            : option == 2
                            ? new int[]{0xFFF4F7FF, 0xFF8F9FCC, 0xFFE0EAFF, 0xFFF4F7FF}
                            : new int[]{0xFFE7F2FC, 0xFF86A9CF, 0xFFE7F2FC}, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float unit = dp(1);
            int bright = selected ? 0xFFEAF5FF : 0xFFB5C9DA;
            int subdued = selected ? 0xBCA9D3F7 : 0x768AA9C5;
            line.setColor(bright);
            fill.setColor(subdued);

            switch (type) {
                case CATEGORY_FRAMES:
                    line.setShader(frameShader);
                    line.setStrokeWidth(dp(option == 1 ? 2f : 2.4f));
                    canvas.drawCircle(cx, cy, dp(option == 2 ? 11.5f : 12.5f), line);
                    line.setShader(null);
                    line.setStrokeWidth(dp(1.2f));
                    line.setColor(0x997FA8CC);
                    canvas.drawCircle(cx, cy, dp(7), line);
                    break;
                case CATEGORY_BANNERS:
                    canvas.drawRoundRect(cx - dp(15), cy - dp(10), cx + dp(15), cy + dp(10), dp(6), dp(6), fill);
                    path.reset();
                    path.moveTo(cx - dp(12), cy + dp(2));
                    path.cubicTo(cx - dp(5), cy - dp(11), cx + dp(1), cy + dp(11), cx + dp(13), cy - dp(4));
                    line.setStrokeWidth(dp(1.8f));
                    canvas.drawPath(path, line);
                    path.reset();
                    path.moveTo(cx - dp(10), cy + dp(6));
                    path.cubicTo(cx - dp(2), cy - dp(1), cx + dp(5), cy + dp(9), cx + dp(12), cy + dp(1));
                    line.setColor(subdued);
                    line.setStrokeWidth(dp(1.1f));
                    canvas.drawPath(path, line);
                    break;
                case CATEGORY_NICKNAMES:
                    path.reset();
                    path.moveTo(cx - dp(13), cy + dp(9));
                    path.lineTo(cx - dp(6), cy - dp(10));
                    path.lineTo(cx + dp(1), cy + dp(9));
                    path.moveTo(cx - dp(10), cy + dp(3));
                    path.lineTo(cx - dp(2), cy + dp(3));
                    path.moveTo(cx + dp(4), cy - dp(2));
                    path.cubicTo(cx + dp(17), cy - dp(7), cx + dp(16), cy + dp(3), cx + dp(15), cy + dp(9));
                    path.moveTo(cx + dp(15), cy + dp(3));
                    path.cubicTo(cx + dp(4), cy, cx + dp(5), cy + dp(10), cx + dp(15), cy + dp(8));
                    canvas.drawPath(path, line);
                    break;
                case CATEGORY_EFFECTS:
                    path.reset();
                    path.moveTo(cx, cy - dp(13));
                    path.lineTo(cx + dp(11), cy - dp(2));
                    path.lineTo(cx + dp(5), cy + dp(11));
                    path.lineTo(cx - dp(7), cy + dp(9));
                    path.lineTo(cx - dp(12), cy - dp(2));
                    path.close();
                    canvas.drawPath(path, line);
                    path.reset();
                    path.moveTo(cx, cy - dp(12));
                    path.lineTo(cx, cy + dp(10));
                    path.moveTo(cx - dp(11), cy - dp(2));
                    path.lineTo(cx + dp(10), cy + dp(5));
                    path.moveTo(cx + dp(11), cy - dp(2));
                    path.lineTo(cx - dp(9), cy + dp(5));
                    line.setColor(subdued);
                    line.setStrokeWidth(dp(1.1f));
                    canvas.drawPath(path, line);
                    break;
                case CATEGORY_THEMES:
                    fill.setColor(0xFF1D2936);
                    canvas.drawRoundRect(cx - dp(11), cy - dp(11), cx + dp(13), cy + dp(8), dp(5), dp(5), fill);
                    fill.setColor(selected ? 0xBBD8EAF8 : 0x8097AEC5);
                    canvas.drawRoundRect(cx - dp(14), cy - dp(8), cx + dp(10), cy + dp(11), dp(5), dp(5), fill);
                    line.setStrokeWidth(dp(1.2f));
                    line.setColor(bright);
                    canvas.drawRoundRect(cx - dp(14), cy - dp(8), cx + dp(10), cy + dp(11), dp(5), dp(5), line);
                    break;
                default:
                    canvas.drawCircle(cx, cy, 10 * unit, line);
            }
        }
    }

    private void applySelection() {
        switch (category) {
            case CATEGORY_FRAMES:
                SeverCrystalSettings.setFrameStyle(selectedOptions[category]);
                break;
            case CATEGORY_BANNERS:
                SeverCrystalSettings.setBannerStyle(selectedOptions[category]);
                break;
            case CATEGORY_NICKNAMES:
                SeverCrystalSettings.setNicknameStyle(selectedOptions[category]);
                break;
            case CATEGORY_EFFECTS:
                SeverCrystalSettings.setEffectStyle(selectedOptions[category]);
                break;
            case CATEGORY_THEMES:
                String key = selectedOptions[category] == 1 ? "Dark Blue" : selectedOptions[category] == 2 ? "Arctic Blue" : "Sever Crystal";
                Theme.ThemeInfo info = Theme.getTheme(key);
                if (info != null) Theme.applyTheme(info);
                finishFragment();
                return;
        }
        previewView.invalidate();
        if (applyButton != null) {
            applyButton.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
            applyButton.setText(getString(R.string.SeverStoreApplied));
            applyButton.postDelayed(() -> {
                if (applyButton != null && !isFinished) applyButton.setText(getString(R.string.SeverStoreApply));
            }, 1200);
        }
    }

    private TextView createText(Context context, String text, float size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(bold ? AndroidUtilities.bold() : AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        view.setIncludeFontPadding(true);
        return view;
    }

    private LinearLayout.LayoutParams linearParams(int width, int height, int left, int top, int right, int bottom) {
        if (width > 0) width = dp(width);
        if (height > 0) height = dp(height);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private GradientDrawable pillBackground(int color, int stroke, int highlight) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{highlight, color});
        drawable.setCornerRadius(dp(18));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private final class CrystalPreviewView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private final SeverCrystalSurfaceDrawable surface = new SeverCrystalSurfaceDrawable(dp(24));
        private int previewCategory;
        private int previewOption;
        private int nicknameShaderOption = -1;
        private Shader nicknameShader;
        private final Matrix nicknameShaderMatrix = new Matrix();
        private int effectShaderOption = -1;
        private Shader effectShader;
        private float touchX;
        private float touchY;
        private float downX;
        private float downY;
        private SpringAnimation xSpring;
        private SpringAnimation ySpring;
        private SpringAnimation previewSpring;
        private final FrameLayout previewFrame;
        private final CrystalAvatarPreview avatarPreview;

        CrystalPreviewView(Context context, FrameLayout previewFrame, CrystalAvatarPreview avatarPreview) {
            super(context);
            this.previewFrame = previewFrame;
            this.avatarPreview = avatarPreview;
            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeWidth(dp(1.2f));
            setContentDescription(getString(R.string.SeverStorePreview));
        }

        void animatePreviewChange() {
            if (previewSpring != null) {
                previewSpring.cancel();
            }
            if (!LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS) || SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW) {
                previewFrame.setScaleX(1f);
                return;
            }
            previewFrame.setScaleX(.965f);
            previewSpring = new SpringAnimation(previewFrame, androidx.dynamicanimation.animation.DynamicAnimation.SCALE_X, 1f);
            previewSpring.setSpring(new SpringForce(1f)
                    .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
                    .setStiffness(420f));
            previewSpring.start();
        }

        void setPreview(int type, int option) {
            if (previewCategory != type || previewOption != option) {
                nicknameShader = null;
                nicknameShaderOption = -1;
                effectShader = null;
                effectShaderOption = -1;
            }
            previewCategory = type;
            previewOption = option;
            avatarPreview.setVisibility(avatarPreview.hasProfileData && (type == CATEGORY_FRAMES || type == CATEGORY_BANNERS || type == CATEGORY_EFFECTS)
                    ? View.VISIBLE : View.GONE);
            avatarPreview.setFrameStyle(type == CATEGORY_FRAMES ? option : SeverCrystalSettings.getFrameStyle());
            positionAvatar(getWidth(), getHeight());
            invalidate();
        }

        private void positionAvatar(int width, int height) {
            if (avatarPreview == null || width <= 0 || height <= 0) {
                return;
            }
            float cx = width * .72f;
            float cy = height * .48f;
            float radius = Math.min(dp(66), height * .34f);
            int size = Math.round(Math.min(dp(92), radius * 1.36f));
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) avatarPreview.getLayoutParams();
            if (params == null) {
                params = new FrameLayout.LayoutParams(size, size);
            }
            if (params.width != size || params.height != size || params.leftMargin != Math.round(cx - size / 2f)
                    || params.topMargin != Math.round(cy - size / 2f)) {
                params.width = size;
                params.height = size;
                params.gravity = Gravity.TOP | Gravity.LEFT;
                params.leftMargin = Math.round(cx - size / 2f);
                params.topMargin = Math.round(cy - size / 2f);
                avatarPreview.setLayoutParams(params);
            }
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            positionAvatar(width, height);
            nicknameShader = null;
            nicknameShaderOption = -1;
            effectShader = null;
            effectShaderOption = -1;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int width = getWidth();
            int height = getHeight();
            surface.setBounds(0, 0, width, height);
            surface.draw(canvas);
            canvas.save();
            canvas.translate(touchX, touchY);
            float cx = width * .72f;
            float cy = height * .48f;
            float radius = Math.min(dp(66), height * .34f);
            switch (previewCategory) {
                case CATEGORY_FRAMES:
                    if (avatarPreview.getVisibility() != View.VISIBLE) {
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(0x55212D3D);
                        canvas.drawCircle(cx, cy, radius * .66f, paint);
                    }
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(1.2f));
                    paint.setColor(0x668FBCE1);
                    paint.setStrokeWidth(dp(1));
                    canvas.drawCircle(cx, cy, radius * .77f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    break;
                case CATEGORY_BANNERS:
                    drawBanner(canvas, cx, cy, radius, previewOption);
                    break;
                case CATEGORY_NICKNAMES:
                    paint.setTextSize(dp(62));
                    paint.setTypeface(AndroidUtilities.bold());
                    paint.setTextAlign(Paint.Align.CENTER);
                    if (nicknameShader == null || nicknameShaderOption != previewOption) {
                        nicknameShader = new LinearGradient(-dp(62), 0, dp(62), 0,
                                previewOption == 1
                                        ? new int[]{0xFF79B9EF, 0xFFC8E5FF, 0xFFFFFFFF, 0xFFC8E5FF, 0xFF79B9EF}
                                        : previewOption == 2
                                        ? new int[]{0xFF9EADBC, 0xFFEAF2FA, 0xFFFFFFFF, 0xFFEAF2FA, 0xFF9EADBC}
                                        : new int[]{0xFFE7F2FC, 0xFF9CCBFA, 0xFFFFFFFF, 0xFF9CCBFA, 0xFFE7F2FC},
                                new float[]{0f, .42f, .5f, .58f, 1f}, Shader.TileMode.MIRROR);
                        nicknameShaderOption = previewOption;
                    }
                    boolean animateNickname = previewOption != 0
                            && LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)
                            && SharedConfig.getDevicePerformanceClass() != SharedConfig.PERFORMANCE_CLASS_LOW;
                    if (animateNickname) {
                        float phase = (SystemClock.uptimeMillis() % 3600L) / 3600f;
                        nicknameShaderMatrix.setTranslate((phase * 4f - 2f) * dp(62), 0);
                        nicknameShader.setLocalMatrix(nicknameShaderMatrix);
                        postInvalidateOnAnimation();
                    } else {
                        nicknameShaderMatrix.reset();
                        nicknameShader.setLocalMatrix(nicknameShaderMatrix);
                    }
                    paint.setShader(nicknameShader);
                    canvas.drawText("Aa", cx, cy + dp(21), paint);
                    paint.setShader(null);
                    break;
                case CATEGORY_EFFECTS:
                    drawEffect(canvas, cx, cy, radius, previewOption);
                    break;
                case CATEGORY_THEMES:
                    drawThemeCard(canvas, cx, cy, radius, previewOption);
                    break;
                default:
                    drawUnavailablePreview(canvas, cx, cy, radius);
                    break;
            }
            // A subtle crystal facet anchors the live preview without distracting from its silhouette.
            path.reset();
            path.moveTo(dp(20), height * .75f);
            path.lineTo(dp(76), height * .64f);
            path.lineTo(dp(111), height * .83f);
            path.lineTo(dp(62), height * .91f);
            path.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x187DB4E6);
            canvas.drawPath(path, paint);
            canvas.restore();
        }

        private void drawBanner(Canvas canvas, float cx, float cy, float radius, int option) {
            rect.set(cx - radius, cy - radius * .55f, cx + radius, cy + radius * .55f);
            paint.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                    option == 0 ? new int[]{0x8069A4D3, 0xB91C2938, 0x709DCBEA} : new int[]{0x8B8AA7E7, 0xB91C2938, 0x8097D9F4},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, dp(18), dp(18), paint);
            paint.setShader(null);
            linePaint.setColor(0xBCE7F4FF);
            linePaint.setStrokeWidth(dp(1.2f));
            path.reset();
            path.moveTo(rect.left + dp(8), cy);
            path.cubicTo(cx - dp(26), cy - dp(26), cx + dp(8), cy + dp(26), rect.right - dp(8), cy - dp(3));
            canvas.drawPath(path, linePaint);
            path.reset();
            path.moveTo(rect.left + dp(13), cy + dp(11));
            path.cubicTo(cx - dp(24), cy + dp(30), cx + dp(7), cy - dp(22), rect.right - dp(12), cy + dp(7));
            linePaint.setColor(0x5586B8E4);
            canvas.drawPath(path, linePaint);
        }

        private void drawEffect(Canvas canvas, float cx, float cy, float radius, int option) {
            if (option == 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1.4f));
                paint.setColor(0x779FC7E8);
                canvas.drawCircle(cx, cy, radius * .62f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x332D4054);
                canvas.drawCircle(cx, cy, radius * .58f, paint);
                return;
            }
            if (option == 1) {
                paint.setStyle(Paint.Style.FILL);
                if (effectShader == null || effectShaderOption != option) {
                    effectShader = new LinearGradient(cx - radius, cy - radius, cx + radius, cy + radius,
                            new int[]{0x6CEAF7FF, 0x245B9CCB, 0x086B9DD1}, null, Shader.TileMode.CLAMP);
                    effectShaderOption = option;
                }
                paint.setShader(effectShader);
                path.reset();
                path.moveTo(cx - radius, cy - radius * .48f);
                path.lineTo(cx - radius * .1f, cy - radius * .68f);
                path.lineTo(cx + radius * .38f, cy + radius * .48f);
                path.lineTo(cx - radius * .26f, cy + radius * .18f);
                path.close();
                canvas.drawPath(path, paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1.2f));
                paint.setColor(0x88D9F0FF);
                canvas.drawPath(path, paint);
                paint.setStyle(Paint.Style.FILL);
                return;
            }

            linePaint.setStrokeWidth(dp(2f));
            linePaint.setColor(0xA9D7EDFF);
            path.reset();
            path.moveTo(cx - radius, cy + radius * .25f);
            path.cubicTo(cx - radius * .62f, cy - radius * .88f, cx + radius * .46f, cy - radius * .74f, cx + radius, cy - radius * .06f);
            canvas.drawPath(path, linePaint);
            linePaint.setStrokeWidth(dp(1f));
            linePaint.setColor(0x6683B8E5);
            path.reset();
            path.moveTo(cx - radius * .9f, cy + radius * .49f);
            path.cubicTo(cx - radius * .32f, cy - radius * .18f, cx + radius * .42f, cy + radius * .78f, cx + radius * .96f, cy + radius * .17f);
            canvas.drawPath(path, linePaint);
        }

        private void drawThemeCard(Canvas canvas, float cx, float cy, float radius, int option) {
            rect.set(cx - radius * .77f, cy - radius * .73f, cx + radius * .77f, cy + radius * .73f);
            int base = option == 1 ? 0xFF111922 : option == 2 ? 0xFFD7E2EA : 0xFF151D27;
            paint.setColor(base);
            canvas.drawRoundRect(rect, dp(19), dp(19), paint);
            paint.setColor(option == 2 ? 0xFF7FAFD4 : 0xFF8DAAC4);
            canvas.drawRoundRect(cx - radius * .50f, cy - dp(20), cx + radius * .45f, cy - dp(13), dp(4), dp(4), paint);
            paint.setColor(option == 2 ? 0xFFEAF2F8 : 0xFF637589);
            canvas.drawRoundRect(cx - radius * .50f, cy - dp(2), cx + radius * .27f, cy + dp(4), dp(4), dp(4), paint);
            canvas.drawRoundRect(cx - radius * .50f, cy + dp(13), cx + radius * .50f, cy + dp(19), dp(4), dp(4), paint);
        }

        private void drawUnavailablePreview(Canvas canvas, float cx, float cy, float radius) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setColor(0xFFC8DDF0);
            if (previewCategory == CATEGORY_BADGES) {
                path.reset();
                path.moveTo(cx, cy - radius * .62f);
                path.lineTo(cx + radius * .5f, cy - radius * .35f);
                path.lineTo(cx + radius * .43f, cy + radius * .22f);
                path.cubicTo(cx + radius * .32f, cy + radius * .48f, cx + radius * .1f, cy + radius * .6f, cx, cy + radius * .68f);
                path.cubicTo(cx - radius * .1f, cy + radius * .6f, cx - radius * .32f, cy + radius * .48f, cx - radius * .43f, cy + radius * .22f);
                path.lineTo(cx - radius * .5f, cy - radius * .35f);
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawCircle(cx, cy, radius * .12f, paint);
            } else {
                float[] heights = {.22f, .43f, .68f, .5f, .82f, .56f, .31f};
                paint.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < heights.length; i++) {
                    float x = cx + (i - 3) * radius * .18f;
                    canvas.drawLine(x, cy - radius * heights[i], x, cy + radius * heights[i], paint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX() - touchX;
                    downY = event.getY() - touchY;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    touchX = Math.max(-dp(12), Math.min(dp(12), event.getX() - downX));
                    touchY = Math.max(-dp(8), Math.min(dp(8), event.getY() - downY));
                    updateAvatarParallax();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    springToRest(true);
                    performClick();
                    return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        private void springToRest(boolean horizontal) {
            if (!LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS) || SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW) {
                touchX = 0;
                touchY = 0;
                updateAvatarParallax();
                invalidate();
                return;
            }
            if (horizontal) {
                if (xSpring != null) xSpring.cancel();
                xSpring = new SpringAnimation(new FloatValueHolder(touchX)).setSpring(new SpringForce(0).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY).setStiffness(360f));
                xSpring.addUpdateListener((animation, value, velocity) -> { touchX = value; updateAvatarParallax(); invalidate(); });
                xSpring.start();
                if (ySpring != null) ySpring.cancel();
                ySpring = new SpringAnimation(new FloatValueHolder(touchY)).setSpring(new SpringForce(0).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY).setStiffness(360f));
                ySpring.addUpdateListener((animation, value, velocity) -> { touchY = value; updateAvatarParallax(); invalidate(); });
                ySpring.start();
            }
        }

        private void updateAvatarParallax() {
            if (avatarPreview != null && avatarPreview.getVisibility() == View.VISIBLE) {
                avatarPreview.setTranslationX(touchX);
                avatarPreview.setTranslationY(touchY);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            if (xSpring != null) xSpring.cancel();
            if (ySpring != null) ySpring.cancel();
            if (previewSpring != null) previewSpring.cancel();
            previewFrame.setScaleX(1f);
            avatarPreview.setTranslationX(0f);
            avatarPreview.setTranslationY(0f);
            super.onDetachedFromWindow();
        }
    }

    private final class CrystalAvatarPreview extends BackupImageView {
        private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix frameMatrix = new Matrix();
        private boolean hasProfileData;
        private int frameStyle = -1;
        private int cachedWidth;
        private int cachedHeight;

        CrystalAvatarPreview(Context context) {
            super(context);
            setRoundRadius(dp(46));
            framePaint.setStyle(Paint.Style.STROKE);
            framePaint.setStrokeWidth(dp(5));
        }

        void setFrameStyle(int style) {
            if (frameStyle != style) {
                frameStyle = style;
                framePaint.setShader(null);
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (frameStyle < 0 || getWidth() <= 0 || getHeight() <= 0) {
                return;
            }
            if (framePaint.getShader() == null || cachedWidth != getWidth() || cachedHeight != getHeight()) {
                cachedWidth = getWidth();
                cachedHeight = getHeight();
                int[] colors = frameStyle == 1
                        ? new int[]{0xFFEAF7FF, 0xFF7AAED3, 0xFFDBF0FF, 0xFF5F8DAE, 0xFFEAF7FF}
                        : frameStyle == 2
                        ? new int[]{0xFFF4F7FF, 0xFFA8B7DB, 0xFFE0EAFF, 0xFF8F9FCC, 0xFFF4F7FF}
                        : new int[]{0xFFE7F2FC, 0xFF9FC8EB, 0xFFDCEBFA, 0xFF86A9CF, 0xFFE7F2FC};
                framePaint.setShader(new android.graphics.SweepGradient(getWidth() / 2f, getHeight() / 2f, colors, null));
            }
            Shader frameShader = framePaint.getShader();
            boolean animateFrame = LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)
                    && SharedConfig.getDevicePerformanceClass() != SharedConfig.PERFORMANCE_CLASS_LOW;
            if (animateFrame) {
                float phase = (SystemClock.uptimeMillis() % 8000L) / 8000f;
                frameMatrix.setRotate(phase * 360f, getWidth() / 2f, getHeight() / 2f);
                frameShader.setLocalMatrix(frameMatrix);
                postInvalidateOnAnimation();
            } else {
                frameMatrix.reset();
                frameShader.setLocalMatrix(frameMatrix);
            }
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f,
                    Math.min(getWidth(), getHeight()) / 2f - dp(3f), framePaint);
        }
    }

}
