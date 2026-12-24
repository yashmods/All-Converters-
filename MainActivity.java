package com.yashmods.allconverters;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.List;

public class MainActivity extends Activity {

    private int bgColor = 0xFFF8FAFC;
    private int textColor = 0xFF0F172A;
    private int mutedColor = 0xFF64748B;
    private int accentColor = 0xFF3B82F6;
    private int borderColor = 0xFFE2E8F0;
    private int surfaceColor = 0xFFFFFFFF;
    private int surfaceAltColor = 0xFFEFF6FF;
    private int selectedColor = 0xFFDBEAFE;

    private LinearLayout content;
    private TextView navHome;
    private TextView navHistory;
    private TextView navSettings;
    private String screen = "home";

    private int catIndex = 0;
    private int fromIndex = 0;
    private int toIndex = 1;
    private EditText inputEdit;
    private TextView outputText;
    private TextView errorText;
    private LinearLayout resultsBox;
    private Button fromButton;
    private Button toButton;
    private LinearLayout categoryGrid;
    private String searchText = "";
    private boolean favoritesOnly = false;
    private TextView chipAll;
    private TextView chipFav;
    private String unitFilter = "";
    private Double lastValue = null;
    private Button favButton;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable saveRunnable;
    private Runnable splashRunnable;
    private boolean splashShowing = false;
    private int onboardIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            prefs().edit().remove("lastCrash").apply();
        } catch (Throwable ignored) {
        }
        startApp();
    }

    private void startApp() {
        try {
            applyThemeColors();
            try {
                getWindow().setStatusBarColor(bgColor);
                getWindow().setNavigationBarColor(bgColor);
            } catch (Throwable ignored) {
            }
            applyWindowSettings();
            if (getBool("showSplash", true)) {
                showSplash();
            } else {
                afterSplash();
            }
        } catch (Throwable e) {
            showSimpleHome(e);
        }
    }

    private String errorText(Throwable e) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.valueOf(e)).append("\n");
        try {
            StackTraceElement[] st = e.getStackTrace();
            int count = Math.min(st.length, 12);
            for (int i = 0; i < count; i++) {
                sb.append(st[i].toString()).append("\n");
            }
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    private Button simpleButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(16);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        return b;
    }

    private void ensureRoot() {
        buildRoot();
    }

    private void showSimpleHome(Throwable cause) {
        try {
            screen = "home";
            ensureRoot();
            updateNav();
            content.removeAllViews();
            content.addView(text("All Converters", 26, textColor, true));
            content.addView(text("38 converters, 267 units",
                    14, mutedColor, false));
            content.addView(spacer(16));
            for (int i = 0; i < Data.CATEGORIES.length; i++) {
                final int index = i;
                Button b = simpleButton(
                        Data.CATEGORIES[i].title + " Converter");
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        openConverter(index);
                    }
                });
                content.addView(b, matchWrap());
                content.addView(spacer(8));
            }
            Button settings = simpleButton("Settings");
            settings.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showSettings();
                }
            });
            content.addView(settings, matchWrap());
        } catch (Throwable e) {
            showErrorScreen("Home", e);
        }
    }

    private void showSimpleConverter(Throwable cause) {
        try {
            screen = "converter";
            ensureRoot();
            updateNav();
            if (catIndex < 0
                    || catIndex >= Data.CATEGORIES.length) {
                catIndex = 0;
            }
            Data.Category cat =
                    Data.CATEGORIES[catIndex];
            if (fromIndex < 0 || fromIndex >= cat.units.length) {
                fromIndex = 0;
            }
            if (toIndex < 0 || toIndex >= cat.units.length) {
                toIndex = cat.units.length > 1 ? 1 : 0;
            }
            content.removeAllViews();
            Button back = simpleButton("<  Back");
            back.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showHome();
                }
            });
            content.addView(back, wrapWrap());
            content.addView(spacer(12));
            content.addView(text(cat.title + " Converter",
                    24, textColor, true));
            content.addView(spacer(16));
            content.addView(text("From", 13, mutedColor, true));
            fromButton = unitButton(cat.units, fromIndex, true);
            content.addView(fromButton, matchWrap());
            content.addView(spacer(10));
            inputEdit = new EditText(this);
            inputEdit.setText("1");
            inputEdit.setSingleLine(true);
            inputEdit.setTextSize(22);
            inputEdit.setInputType(InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL
                    | InputType.TYPE_NUMBER_FLAG_SIGNED);
            inputEdit.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(
                        CharSequence s, int a, int b, int c) { }
                public void onTextChanged(
                        CharSequence s, int a, int b, int c) {
                    updateConversion(true);
                }
                public void afterTextChanged(Editable s) { }
            });
            content.addView(inputEdit, matchWrap());
            content.addView(spacer(10));
            content.addView(text("To", 13, mutedColor, true));
            toButton = unitButton(cat.units, toIndex, false);
            content.addView(toButton, matchWrap());
            content.addView(spacer(10));
            outputText = text("", 24, textColor, true);
            content.addView(outputText, matchWrap());
            errorText = text("", 13, 0xFFDC2626, false);
            content.addView(errorText, matchWrap());
            resultsBox = new LinearLayout(this);
            resultsBox.setOrientation(LinearLayout.VERTICAL);
            content.addView(resultsBox, matchWrap());
            updateConversion(false);
        } catch (Throwable e) {
            showErrorScreen("Converter", e);
        }
    }

    private void showSimpleSettings(Throwable cause) {
        try {
            screen = "settings";
            ensureRoot();
            updateNav();
            content.removeAllViews();
            content.addView(text("Settings", 24, textColor, true));
            content.addView(spacer(16));
            final Button dark = simpleButton("Dark Mode: "
                    + (getBool("darkMode", false) ? "ON" : "OFF"));
            dark.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        boolean now = !getBool("darkMode", false);
                        prefs().edit().putBoolean("darkMode", now).apply();
                        applyThemeColors();
                        buildRoot();
                        showSettings();
                    } catch (Throwable e) {
                        toast("Saved. Restart app.");
                    }
                }
            });
            content.addView(dark, matchWrap());
            content.addView(spacer(10));
            Button home = simpleButton("Back to Home");
            home.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showHome();
                }
            });
            content.addView(home, matchWrap());
        } catch (Throwable e) {
            showErrorScreen("Settings", e);
        }
    }

    private void showErrorScreen(String where, Throwable e) {
        try {
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(48, 48, 48, 48);
            root.setBackgroundColor(0xFFF8FAFC);
            TextView title = new TextView(this);
            title.setText("All Converters");
            title.setTextSize(26);
            title.setTextColor(0xFF0F172A);
            root.addView(title);
            TextView body = new TextView(this);
            body.setText("Tap the button to open converters.");
            body.setTextSize(16);
            body.setTextColor(0xFF334155);
            body.setPadding(0, 24, 0, 32);
            root.addView(body);
            Button open = new Button(this);
            open.setText("Open Converters");
            open.setTextSize(18);
            open.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showSimpleHome(null);
                }
            });
            root.addView(open);
            TextView info = new TextView(this);
            info.setText(where + ": " + String.valueOf(e));
            info.setTextSize(11);
            info.setTextColor(0xFF94A3B8);
            info.setPadding(0, 32, 0, 0);
            root.addView(info);
            setContentView(root);
        } catch (Throwable ignored) {
        }
    }
    private ImageView imageViewFor(String name, String description) {
        ImageView iv = new ImageView(this);
        iv.setContentDescription(description);
        try {
            int resId = getResources().getIdentifier(
                    name, "drawable", getPackageName());
            if (resId != 0) {
                iv.setImageResource(resId);
            } else {
                iv.setBackground(gradient(0xFF3B82F6, 0xFFEC4899, 0));
            }
        } catch (Throwable e) {
            try {
                iv.setBackground(gradient(0xFF3B82F6, 0xFFEC4899, 0));
            } catch (Throwable ignored) {
            }
        }
        return iv;
    }

    private void showSplash() {
        splashShowing = true;
        screen = "splash";
        ImageView iv = imageViewFor("splash", "All Converters splash image");
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(0xFF4F46E5);
        iv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finishSplash();
            }
        });
        setContentView(iv);
        int seconds = getIntPref("splashSeconds", 2);
        if (seconds < 1) {
            seconds = 1;
        }
        if (seconds > 5) {
            seconds = 5;
        }
        splashRunnable = new Runnable() {
            public void run() {
                finishSplash();
            }
        };
        handler.postDelayed(splashRunnable, seconds * 1000L);
    }

    private void finishSplash() {
        try {
            finishSplashInternal();
        } catch (Throwable e) {
            showSimpleHome(e);
        }
    }

    private void finishSplashInternal() {
        if (!splashShowing) {
            return;
        }
        splashShowing = false;
        if (splashRunnable != null) {
            handler.removeCallbacks(splashRunnable);
            splashRunnable = null;
        }
        afterSplash();
    }

    private void afterSplash() {
        try {
            afterSplashInternal();
        } catch (Throwable e) {
            showSimpleHome(e);
        }
    }

    private void afterSplashInternal() {
        buildRoot();
        boolean firstTime = !getBool("onboardingDone", false);
        boolean everyLaunch = getBool("getStartedEvery", false);
        if (firstTime || everyLaunch) {
            showOnboarding(0);
        } else {
            showHome();
        }
    }

    private void showOnboarding(int index) {
        try {
            showOnboardingInternal(index);
        } catch (Throwable e) {
            try { prefs().edit().putBoolean("onboardingDone", true).apply(); } catch (Throwable ignored) { } showHome();
        }
    }

    private void showOnboardingInternal(int index) {
        String[] images = new String[] {
                "onboard_1", "onboard_2", "onboard_3", "onboard_4", "onboard_5"};
        String[] titles = new String[] {
                "Welcome to All Converters",
                "Search Anything",
                "Favorites and Dark Mode",
                "Copy, Share, Paste",
                "Your App, Your Way"};
        String[] descs = new String[] {
                "38 converters and 267 units, fast and fully offline.",
                "Search by name, unit or symbol, like joule, mpg or psi.",
                "Star the converters you use most. Dark mode for night.",
                "One tap copy, share and paste, plus quick values.",
                "History and 22 settings. Make the app yours."};
        if (index < 0) {
            index = 0;
        }
        if (index > 4) {
            index = 4;
        }
        onboardIndex = index;
        screen = "onboarding";
        updateNav();
        content.removeAllViews();

        ImageView iv = imageViewFor(images[index],
                "Get started image " + (index + 1) + " of 5");
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAdjustViewBounds(true);
        iv.setBackground(rounded(surfaceColor, 24, borderColor));
        content.addView(iv, matchWrap());
        content.addView(spacer(18));

        TextView title = text(titles[index], 24, textColor, true);
        title.setGravity(Gravity.CENTER);
        content.addView(title, matchWrap());
        content.addView(spacer(8));
        TextView desc = text(descs[index], 15, mutedColor, false);
        desc.setGravity(Gravity.CENTER);
        content.addView(desc, matchWrap());
        content.addView(spacer(18));

        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < 5; i++) {
            TextView dot = text(i == index ? "\u25cf" : "\u25cb", 18,
                    i == index ? accentColor : mutedColor, true);
            dot.setPadding(dp(5), 0, dp(5), 0);
            dots.addView(dot);
        }
        content.addView(dots, matchWrap());
        content.addView(spacer(20));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        if (index > 0) {
            Button back = plainButton("Back");
            back.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    buzz(v);
                    showOnboarding(onboardIndex - 1);
                }
            });
            buttons.addView(back, wrapWrap());
            buttons.addView(spacerWidth(10));
        } else {
            Button skip = plainButton("Skip");
            skip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    buzz(v);
                    finishOnboarding();
                }
            });
            buttons.addView(skip, wrapWrap());
            buttons.addView(spacerWidth(10));
        }
        View space = new View(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        buttons.addView(space);
        final boolean last = index == 4;
        Button next = plainButton(last ? "Get Started" : "Next");
        next.setTextColor(0xFFFFFFFF);
        next.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        next.setBackground(rounded(accentColor, 999, 0));
        next.setPadding(dp(28), dp(14), dp(28), dp(14));
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                buzz(v);
                if (last) {
                    finishOnboarding();
                } else {
                    showOnboarding(onboardIndex + 1);
                }
            }
        });
        buttons.addView(next, wrapWrap());
        content.addView(buttons, matchWrap());
    }

    private void finishOnboarding() {
        try {
            finishOnboardingInternal();
        } catch (Throwable e) {
            showHome();
        }
    }

    private void finishOnboardingInternal() {
        prefs().edit().putBoolean("onboardingDone", true).apply();
        showHome();
    }

    private void buzz(View v) {
        try {
            if (v != null && getBool("haptic", false)) {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
        } catch (Throwable ignored) {
        }
    }

    private void applyWindowSettings() {
        try {
            if (getBool("keepScreenOn", false)) {
                getWindow().addFlags(
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------- root and navigation ----------

    private void buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(surfaceColor);
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        navHome = navButton("Home", new View.OnClickListener() {
            public void onClick(View v) { showHome(); }
        });
        navHistory = navButton("History", new View.OnClickListener() {
            public void onClick(View v) { showHistory(); }
        });
        navSettings = navButton("Settings", new View.OnClickListener() {
            public void onClick(View v) { showSettings(); }
        });
        nav.addView(navHome);
        nav.addView(navHistory);
        nav.addView(navSettings);
        root.addView(nav, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private TextView navButton(String text, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(8), dp(12), dp(8), dp(12));
        tv.setOnClickListener(listener);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    private void updateNav() {
        String active = "converter".equals(screen) ? "home" : screen;
        styleNav(navHome, "home".equals(active));
        styleNav(navHistory, "history".equals(active));
        styleNav(navSettings, "settings".equals(active));
    }

    private void styleNav(TextView tv, boolean active) {
        if (tv == null) {
            return;
        }
        tv.setTextColor(active ? accentColor : mutedColor);
        tv.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setBackground(active ? rounded(surfaceAltColor, 16, 0) : null);
    }

    // ---------- home ----------

    private void showHome() {
        try {
            showHomeInternal();
        } catch (Throwable e) {
            showSimpleHome(e);
        }
    }

    private void showHomeInternal() {
        if (content == null) {
            buildRoot();
        }
        screen = "home";
        updateNav();
        content.removeAllViews();

        content.addView(text("All Converters", 26, textColor, true));
        content.addView(text(Data.CATEGORIES.length + " converters, "
                + totalUnits() + " units", 14, mutedColor, false));
        content.addView(spacer(16));
        content.addView(text("Hello!", 24, textColor, true));
        content.addView(text("What do you want to convert today?", 15, mutedColor, false));
        content.addView(spacer(16));

        EditText search = new EditText(this);
        search.setHint("Search 38 converters, units, keywords");
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setTextColor(textColor);
        search.setHintTextColor(mutedColor);
        if (searchText.length() > 0) {
            search.setText(searchText);
            search.setSelection(searchText.length());
        }
        search.setPadding(dp(18), dp(14), dp(18), dp(14));
        search.setBackground(rounded(surfaceColor, 999, borderColor));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                searchText = s.toString();
                fillCategoryGrid(searchText);
            }
            public void afterTextChanged(Editable s) { }
        });
        content.addView(search, matchWrap());
        content.addView(spacer(12));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chipAll = filterChip("All", false);
        chipFav = filterChip("Favorites", true);
        chips.addView(chipAll);
        chips.addView(spacerWidth(10));
        chips.addView(chipFav);
        content.addView(chips, matchWrap());
        updateFilterChips();
        content.addView(spacer(20));
        content.addView(text("Converter Categories", 18, textColor, true));
        content.addView(spacer(12));

        categoryGrid = new LinearLayout(this);
        categoryGrid.setOrientation(LinearLayout.VERTICAL);
        content.addView(categoryGrid, matchWrap());
        fillCategoryGrid(searchText);

        content.addView(spacer(20));
        content.addView(text("Recent Conversions", 18, textColor, true));
        content.addView(spacer(12));
        List<String[]> history = loadHistory();
        if (history.isEmpty()) {
            content.addView(text("No conversions yet. Pick a category to start.", 14, mutedColor, false));
        } else {
            int count = Math.min(3, history.size());
            for (int i = 0; i < count; i++) {
                content.addView(historyRow(history.get(i), i));
                content.addView(spacer(8));
            }
        }
    }

    private void fillCategoryGrid(String filter) {
        try {
            fillCategoryGridInternal(filter);
        } catch (Throwable ignored) {
        }
    }

    private void fillCategoryGridInternal(String filter) {
        if (categoryGrid == null) {
            return;
        }
        categoryGrid.removeAllViews();
        String q = filter == null ? "" : filter.trim().toLowerCase();
        List<Integer> shown = new ArrayList<Integer>();
        for (int i = 0; i < Data.CATEGORIES.length; i++) {
            Data.Category cat = Data.CATEGORIES[i];
            if (favoritesOnly && !isFavorite(i)) {
                continue;
            }
            String hay = (cat.title + " " + cat.desc + " " + cat.keywords
                    + " " + cat.badge).toLowerCase();
            for (int u = 0; u < cat.units.length; u++) {
                hay += " " + cat.units[u].toLowerCase();
            }
            if (q.length() == 0 || hay.indexOf(q) >= 0) {
                shown.add(Integer.valueOf(i));
            }
        }
        if (shown.isEmpty()) {
            categoryGrid.addView(text(favoritesOnly
                    ? "No favorites yet. Open a converter and tap Favorite."
                    : "No converter found", 14, mutedColor, false));
            return;
        }
        int columns = getBool("listView", false) ? 1 : 2;
        for (int r = 0; r < shown.size(); r += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(categoryCard(shown.get(r).intValue()));
            if (columns == 2 && r + 1 < shown.size()) {
                row.addView(spacerWidth(12));
                row.addView(categoryCard(shown.get(r + 1).intValue()));
            } else if (columns == 2) {
                row.addView(spacerWidth(12));
                View empty = new View(this);
                empty.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(empty);
            }
            categoryGrid.addView(row, matchWrap());
            categoryGrid.addView(spacer(12));
        }
    }

    private View categoryCard(final int index) {
        Data.Category cat = Data.CATEGORIES[index];
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setMinimumHeight(dp(112));
        card.setBackground(gradient(cat.color1, cat.color2, 20));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        String badgeText = getBool("showBadges", true)
                ? cat.badge + "  " : "";
        card.addView(text(badgeText + cat.title
                + (isFavorite(index) ? "  \u2605" : ""), 17, 0xFF0F172A, true));
        card.addView(spacer(6));
        card.addView(text(cat.desc, 13, 0xFF334155, false));
        card.setContentDescription(cat.title + " converter");
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                buzz(v);
                openConverter(index);
            }
        });
        return card;
    }

    // ---------- converter ----------

    private void openConverter(int index) {
        try {
            openConverterInternal(index);
        } catch (Throwable e) {
            showSimpleConverter(e);
        }
    }

    private void openConverterInternal(int index) {
        if (index < 0 || index >= Data.CATEGORIES.length) {
            index = 0;
        }
        catIndex = index;
        fromIndex = 0;
        toIndex = Data.CATEGORIES[index].units.length > 1 ? 1 : 0;
        showConverter();
    }

    private void showConverter() {
        try {
            showConverterInternal();
        } catch (Throwable e) {
            showSimpleConverter(e);
        }
    }

    private void showConverterInternal() {
        if (content == null) {
            buildRoot();
        }
        if (catIndex < 0 || catIndex >= Data.CATEGORIES.length) {
            catIndex = 0;
        }
        unitFilter = "";
        lastValue = null;
        screen = "converter";
        updateNav();
        content.removeAllViews();
        Data.Category cat = Data.CATEGORIES[catIndex];

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = plainButton("<  Back");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showHome(); }
        });
        header.addView(back, wrapWrap());
        View headerSpace = new View(this);
        headerSpace.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(headerSpace);
        favButton = plainButton(isFavorite(catIndex) ? "Favorited \u2605" : "Favorite");
        favButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    toggleFavorite(catIndex);
                    if (favButton != null) {
                        favButton.setText(isFavorite(catIndex)
                                ? "Favorited \u2605" : "Favorite");
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        header.addView(favButton, wrapWrap());
        content.addView(header, matchWrap());
        content.addView(spacer(10));
        content.addView(text(cat.title + " Converter", 24, textColor, true));
        content.addView(text(cat.desc + "  (" + cat.units.length + " units)",
                14, mutedColor, false));
        content.addView(spacer(18));

        content.addView(text("From", 13, mutedColor, true));
        content.addView(spacer(6));
        fromButton = unitButton(cat.units, fromIndex, true);
        content.addView(fromButton, matchWrap());
        content.addView(spacer(10));

        inputEdit = new EditText(this);
        String defaultValue = String.valueOf(
                getIntPref("defaultValue", 1));
        inputEdit.setText(defaultValue);
        inputEdit.setSelection(defaultValue.length());
        inputEdit.setSingleLine(true);
        inputEdit.setTextSize(22);
        inputEdit.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        inputEdit.setTextColor(textColor);
        inputEdit.setHintTextColor(mutedColor);
        inputEdit.setPadding(dp(18), dp(16), dp(18), dp(16));
        inputEdit.setBackground(rounded(surfaceColor, 18, borderColor));
        inputEdit.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                updateConversion(true);
            }
            public void afterTextChanged(Editable s) { }
        });
        content.addView(inputEdit, matchWrap());
        content.addView(spacer(10));
        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.addView(quickChip("1", "1"));
        quick.addView(spacerWidth(8));
        quick.addView(quickChip("10", "10"));
        quick.addView(spacerWidth(8));
        quick.addView(quickChip("100", "100"));
        quick.addView(spacerWidth(8));
        quick.addView(quickChip("1000", "1000"));
        quick.addView(spacerWidth(8));
        quick.addView(quickChip("Clear", ""));
        content.addView(quick, matchWrap());
        content.addView(spacer(14));

        Button swap = new Button(this);
        swap.setText("Swap");
        swap.setTextColor(0xFFFFFFFF);
        swap.setTextSize(16);
        swap.setBackground(rounded(accentColor, 999, 0));
        swap.setPadding(dp(24), dp(12), dp(24), dp(12));
        LinearLayout swapRow = new LinearLayout(this);
        swapRow.setGravity(Gravity.CENTER);
        swapRow.addView(swap, wrapWrap());
        swap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
              try {
                int t = fromIndex;
                fromIndex = toIndex;
                toIndex = t;
                Data.Category swapCat =
                        Data.CATEGORIES[catIndex];
                if (fromButton != null) {
                    fromButton.setText(
                            swapCat.units[fromIndex] + "  v");
                }
                if (toButton != null) {
                    toButton.setText(swapCat.units[toIndex] + "  v");
                }
                String out = outputText.getText().toString().replace(",", "");
                if (out.length() > 0) {
                    inputEdit.setText(out);
                    inputEdit.setSelection(out.length());
                } else {
                    updateConversion(true);
                }
              } catch (Throwable ignored) {
              }
            }
        });
        content.addView(swapRow, matchWrap());
        content.addView(spacer(14));

        content.addView(text("To", 13, mutedColor, true));
        content.addView(spacer(6));
        toButton = unitButton(cat.units, toIndex, false);
        content.addView(toButton, matchWrap());
        content.addView(spacer(10));

        outputText = text("", 24, textColor, true);
        outputText.setPadding(dp(18), dp(16), dp(18), dp(16));
        outputText.setBackground(rounded(surfaceAltColor, 18, borderColor));
        outputText.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyText(outputText.getText().toString(), true);
            }
        });
        content.addView(outputText, matchWrap());
        content.addView(spacer(10));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button copyBtn = plainButton("Copy");
        copyBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyText(outputText.getText().toString(), true);
            }
        });
        actions.addView(copyBtn, wrapWrap());
        actions.addView(spacerWidth(8));
        Button shareBtn = plainButton("Share");
        shareBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { shareResult(); }
        });
        actions.addView(shareBtn, wrapWrap());
        actions.addView(spacerWidth(8));
        Button pasteBtn = plainButton("Paste");
        pasteBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pasteValue(); }
        });
        actions.addView(pasteBtn, wrapWrap());
        content.addView(actions, matchWrap());

        errorText = text("", 13, 0xFFDC2626, false);
        content.addView(spacer(6));
        content.addView(errorText);
        content.addView(spacer(16));
        content.addView(text("All Results (tap to copy)", 16, textColor, true));
        content.addView(spacer(10));
        EditText unitSearch = new EditText(this);
        unitSearch.setHint("Filter units");
        unitSearch.setSingleLine(true);
        unitSearch.setTextSize(15);
        unitSearch.setTextColor(textColor);
        unitSearch.setHintTextColor(mutedColor);
        unitSearch.setPadding(dp(16), dp(12), dp(16), dp(12));
        unitSearch.setBackground(rounded(surfaceColor, 999, borderColor));
        unitSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                unitFilter = s.toString();
                fillResults(lastValue);
            }
            public void afterTextChanged(Editable s) { }
        });
        content.addView(unitSearch, matchWrap());
        content.addView(spacer(10));

        resultsBox = new LinearLayout(this);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(resultsBox, matchWrap());

        if (getBool("autoPaste", false)) {
            autoPasteValue();
        } else {
            updateConversion(false);
        }
    }

    private Button unitButton(final String[] units, int selected,
            final boolean isFrom) {
        final Button b = simpleButton(units[selected] + "  v");
        b.setGravity(Gravity.CENTER);
        b.setBackground(rounded(surfaceColor, 18, borderColor));
        b.setTextColor(textColor);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    AlertDialog.Builder builder =
                            new AlertDialog.Builder(MainActivity.this);
                    builder.setTitle(isFrom ? "From unit" : "To unit");
                    builder.setItems(units,
                            new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog,
                                int which) {
                            try {
                                if (isFrom) {
                                    fromIndex = which;
                                } else {
                                    toIndex = which;
                                }
                                b.setText(units[which] + "  v");
                                updateConversion(true);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                    builder.show();
                } catch (Throwable e) {
                    try {
                        int current = isFrom ? fromIndex : toIndex;
                        int next = (current + 1) % units.length;
                        if (isFrom) {
                            fromIndex = next;
                        } else {
                            toIndex = next;
                        }
                        b.setText(units[next] + "  v");
                        updateConversion(true);
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
        return b;
    }

    private void updateConversion(boolean save) {
        try {
            updateConversionInternal(save);
        } catch (Throwable ignored) {
        }
    }

    private void updateConversionInternal(boolean save) {
        if (inputEdit == null || outputText == null || errorText == null) {
            return;
        }
        if (catIndex < 0 || catIndex >= Data.CATEGORIES.length) {
            catIndex = 0;
        }
        Data.Category cat = Data.CATEGORIES[catIndex];
        if (fromIndex < 0 || fromIndex >= cat.units.length) {
            fromIndex = 0;
        }
        if (toIndex < 0 || toIndex >= cat.units.length) {
            toIndex = cat.units.length > 1 ? 1 : 0;
        }
        String raw = inputEdit.getText().toString().trim().replace(",", "");
        errorText.setText("");
        if (raw.length() == 0 || "-".equals(raw) || ".".equals(raw)
                || "-.".equals(raw)) {
            lastValue = null;
            outputText.setText("");
            fillResults(null);
            return;
        }
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            lastValue = null;
            errorText.setText("Please enter a valid number");
            outputText.setText("");
            fillResults(null);
            return;
        }
        lastValue = Double.valueOf(value);
        final double out = Data.convert(catIndex, value, fromIndex, toIndex);
        if (Double.isNaN(out) || Double.isInfinite(out)) {
            errorText.setText("Cannot convert this value. Try a non-zero number.");
            outputText.setText("");
            fillResults(lastValue);
            return;
        }
        final String outText = fmt(out);
        outputText.setText(outText);
        fillResults(lastValue);

        if (save) {
            if (saveRunnable != null) {
                handler.removeCallbacks(saveRunnable);
            }
            final String historyText = Data.format(value) + " "
                    + cat.units[fromIndex] + " -> " + outText + " " + cat.units[toIndex];
            final int savedCat = catIndex;
            saveRunnable = new Runnable() {
                public void run() {
                    if (getBool("saveHistory", true)) {
                        addHistory(savedCat, historyText);
                    }
                    if (getBool("autoCopy", false)) {
                        copyText(outText, false);
                    }
                }
            };
            handler.postDelayed(saveRunnable, 700);
        }
    }

    private void fillResults(Double value) {
        try {
            fillResultsInternal(value);
        } catch (Throwable ignored) {
        }
    }

    private void fillResultsInternal(Double value) {
        if (resultsBox == null) {
            return;
        }
        resultsBox.removeAllViews();
        Data.Category cat = Data.CATEGORIES[catIndex];
        String q = unitFilter == null ? "" : unitFilter.trim().toLowerCase();
        int shown = 0;
        for (int i = 0; i < cat.units.length; i++) {
            if (q.length() > 0 && cat.units[i].toLowerCase().indexOf(q) < 0) {
                continue;
            }
            shown++;
            final int unitIndex = i;
            String result = value == null ? "-"
                    : fmt(Data.convert(
                            catIndex, value.doubleValue(), fromIndex, i));
            if (result.length() == 0) {
                result = "-";
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(16), dp(13), dp(16), dp(13));
            row.setBackground(rounded(i == toIndex ? selectedColor : surfaceColor, 14, borderColor));
            TextView unit = text(cat.units[i], 14, mutedColor, false);
            unit.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(unit);
            row.addView(text(result, 15, textColor, true));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        toIndex = unitIndex;
                        if (toButton != null) {
                            toButton.setText(Data
                                    .CATEGORIES[catIndex]
                                    .units[toIndex] + "  v");
                        }
                        updateConversion(true);
                        if (outputText != null) {
                            copyText(outputText.getText().toString(), true);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            resultsBox.addView(row, matchWrap());
            resultsBox.addView(spacer(8));
        }
        if (shown == 0) {
            resultsBox.addView(text("No unit found", 14, mutedColor, false));
        }
    }

    // ---------- history ----------

    private void showHistory() {
        try {
            showHistoryInternal();
        } catch (Throwable e) {
            showSimpleHome(e);
        }
    }

    private void showHistoryInternal() {
        if (content == null) {
            buildRoot();
        }
        screen = "history";
        updateNav();
        content.removeAllViews();
        content.addView(text("History", 24, textColor, true));
        content.addView(spacer(16));
        List<String[]> history = loadHistory();
        if (history.isEmpty()) {
            content.addView(text("No conversions yet.", 14, mutedColor, false));
        } else {
            for (int i = 0; i < history.size(); i++) {
                content.addView(historyRow(history.get(i), i));
                content.addView(spacer(8));
            }
            content.addView(spacer(10));
            Button clear = plainButton("Clear History");
            clear.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs().edit().remove("history").apply();
                    showHistory();
                    toast("History cleared");
                }
            });
            content.addView(clear, wrapWrap());
        }
    }

    private View historyRow(final String[] item, final int position) {
        final int index = item != null && item.length > 0
                ? parseIntSafe(item[0], 0) : 0;
        final String itemText = item != null && item.length > 1
                ? item[1] : "";
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(12), dp(13));
        row.setBackground(rounded(surfaceColor, 14, borderColor));
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(text(itemText, 15, textColor, true));
        String catName = index >= 0 && index < Data.CATEGORIES.length
                ? Data.CATEGORIES[index].title : "";
        String time = item.length > 2 ? formatTime(item[2]) : "";
        left.addView(text(time.length() > 0 ? catName + "  \u00b7  " + time : catName,
                12, mutedColor, false));
        row.addView(left);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        TextView copy = smallAction("Copy");
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { copyText(itemText, true); }
        });
        right.addView(copy);
        TextView delete = smallAction("Delete");
        delete.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                deleteHistoryAt(position);
                toast("Deleted");
                if ("history".equals(screen)) {
                    showHistory();
                } else {
                    showHome();
                }
            }
        });
        right.addView(delete);
        row.addView(right);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (index >= 0 && index < Data.CATEGORIES.length) {
                    openConverter(index);
                }
            }
        });
        return row;
    }

    private List<String[]> loadHistory() {
        List<String[]> list = new ArrayList<String[]>();
        String raw = getStringPref("history", "");
        if (raw == null || raw.length() == 0) {
            return list;
        }
        String[] lines = raw.split("\n");
        for (int i = 0; i < lines.length; i++) {
            int sep = lines[i].indexOf('|');
            if (sep <= 0) {
                continue;
            }
            String cat = lines[i].substring(0, sep);
            String rest = lines[i].substring(sep + 1);
            int sep2 = rest.indexOf('|');
            if (sep2 > 0 && isAllDigits(rest.substring(0, sep2))) {
                list.add(new String[] {cat, rest.substring(sep2 + 1),
                        rest.substring(0, sep2)});
            } else {
                list.add(new String[] {cat, rest, ""});
            }
        }
        return list;
    }

    private void addHistory(int index, String text) {
        List<String[]> list = loadHistory();
        if (!list.isEmpty() && text.equals(list.get(0)[1])) {
            return;
        }
        list.add(0, new String[] {String.valueOf(index), text,
                String.valueOf(System.currentTimeMillis())});
        int limit = getIntPref("historyLimit", 50);
        if (limit < 1) {
            limit = 50;
        }
        while (list.size() > limit) {
            list.remove(list.size() - 1);
        }
        saveHistoryList(list);
    }

    // ---------- settings ----------

    private void showSettings() {
        try {
            showSettingsInternal();
        } catch (Throwable e) {
            showSimpleSettings(e);
        }
    }

    private void showSettingsInternal() {
        if (content == null) {
            buildRoot();
        }
        screen = "settings";
        updateNav();
        content.removeAllViews();
        content.addView(text("Settings", 24, textColor, true));
        content.addView(text("22 settings. Everything works offline.",
                14, mutedColor, false));
        content.addView(spacer(18));

        content.addView(text("Appearance", 16, accentColor, true));
        content.addView(spacer(10));
        content.addView(settingSwitch("Dark Mode", "darkMode", false));
        content.addView(spacer(12));
        content.addView(cycleButton("Accent Color",
                accentLabel(), "accent",
                new int[] {0, 1, 2, 3, 4},
                new String[] {"Blue", "Green", "Purple", "Orange", "Pink"}),
                wrapWrap());
        content.addView(spacer(12));
        content.addView(settingSwitch("Larger Text", "largerText", false));
        content.addView(spacer(12));
        content.addView(settingSwitch("List View on Home", "listView", false));
        content.addView(spacer(12));
        content.addView(settingSwitch("Show Unit Badges", "showBadges", true));
        content.addView(spacer(24));

        content.addView(text("Converter", 16, accentColor, true));
        content.addView(spacer(10));
        content.addView(cycleButton("Decimal Places",
                decimalsLabel(), "decimals",
                new int[] {-1, 2, 4, 6, 8},
                new String[] {"Auto", "2", "4", "6", "8"}),
                wrapWrap());
        content.addView(spacer(12));
        content.addView(settingSwitch("Comma in Numbers", "grouping", false));
        content.addView(spacer(12));
        content.addView(cycleButton("Default Value",
                String.valueOf(getIntPref("defaultValue", 1)),
                "defaultValue",
                new int[] {1, 0, 10, 100},
                new String[] {"1", "0", "10", "100"}),
                wrapWrap());
        content.addView(spacer(12));
        content.addView(settingSwitch("Auto Copy Result", "autoCopy", false));
        content.addView(spacer(12));
        content.addView(settingSwitch("Auto Paste on Open", "autoPaste", false));
        content.addView(spacer(12));
        content.addView(settingSwitch("Touch Vibration", "haptic", false));
        content.addView(spacer(12));
        content.addView(settingSwitch("Keep Screen On", "keepScreenOn", false));
        content.addView(spacer(24));

        content.addView(text("Splash and Get Started", 16, accentColor, true));
        content.addView(spacer(10));
        content.addView(settingSwitch("Show Splash Image", "showSplash", true));
        content.addView(spacer(12));
        content.addView(cycleButton("Splash Time",
                getIntPref("splashSeconds", 2) + " sec",
                "splashSeconds",
                new int[] {1, 2, 3},
                new String[] {"1 sec", "2 sec", "3 sec"}),
                wrapWrap());
        content.addView(spacer(12));
        content.addView(settingSwitch("Get Started on Every Launch",
                "getStartedEvery", false));
        content.addView(spacer(12));
        Button again = plainButton("Show Get Started Again");
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                buzz(v);
                showOnboarding(0);
            }
        });
        content.addView(again, wrapWrap());
        content.addView(spacer(24));

        content.addView(text("History and Data", 16, accentColor, true));
        content.addView(spacer(10));
        content.addView(settingSwitch("Save History", "saveHistory", true));
        content.addView(spacer(12));
        content.addView(cycleButton("History Limit",
                String.valueOf(getIntPref("historyLimit", 50)),
                "historyLimit",
                new int[] {10, 25, 50, 100},
                new String[] {"10", "25", "50", "100"}),
                wrapWrap());
        content.addView(spacer(12));
        Button export = plainButton("Export History");
        export.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                buzz(v);
                exportHistory();
            }
        });
        content.addView(export, wrapWrap());
        content.addView(spacer(12));
        Button clear = plainButton("Clear History");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs().edit().remove("history").apply();
                toast("History cleared");
            }
        });
        content.addView(clear, wrapWrap());
        content.addView(spacer(12));
        Button clearFav = plainButton("Clear Favorites");
        clearFav.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs().edit().remove("favorites").apply();
                toast("Favorites cleared");
            }
        });
        content.addView(clearFav, wrapWrap());
        content.addView(spacer(12));
        Button reset = plainButton("Reset App Data");
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
              try {
                prefs().edit().clear().apply();
                favoritesOnly = false;
                searchText = "";
                applyThemeColors();
                getWindow().setStatusBarColor(bgColor);
                getWindow().setNavigationBarColor(bgColor);
                applyWindowSettings();
                buildRoot();
                showSettings();
                toast("App data reset");
              } catch (Throwable e) {
                showSimpleSettings(e);
              }
            }
        });
        content.addView(reset, wrapWrap());
        content.addView(spacer(24));
        content.addView(text("All Converters v3.7", 13, mutedColor, false));
        content.addView(text(Data.CATEGORIES.length + " converters, "
                + totalUnits() + " units. Native Java, works offline.",
                13, mutedColor, false));
    }

    private String accentLabel() {
        String[] names = new String[] {
                "Blue", "Green", "Purple", "Orange", "Pink"};
        int i = getIntPref("accent", 0);
        if (i < 0 || i >= names.length) {
            i = 0;
        }
        return names[i];
    }

    private Button cycleButton(final String title, String value,
            final String key, final int[] options, final String[] labels) {
        Button b = plainButton(title + ": " + value);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
              try {
                buzz(v);
                int current = getIntPref(key, options[0]);
                int nextIndex = 0;
                for (int i = 0; i < options.length; i++) {
                    if (options[i] == current) {
                        nextIndex = (i + 1) % options.length;
                    }
                }
                prefs().edit().putInt(key, options[nextIndex]).apply();
                if ("accent".equals(key)) {
                    applyThemeColors();
                    buildRoot();
                }
                showSettings();
                toast(title + ": " + labels[nextIndex]);
              } catch (Throwable e) {
                showSimpleSettings(e);
              }
            }
        });
        return b;
    }

    private void exportHistory() {
        List<String[]> list = loadHistory();
        if (list.isEmpty()) {
            toast("No history to export");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("All Converters history\n");
        for (int i = 0; i < list.size(); i++) {
            sb.append(list.get(i)[1]).append("\n");
        }
        String text = sb.toString();
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(intent, "Export history"));
        } catch (Throwable e) {
            copyText(text, true);
        }
    }

    private View settingSwitch(String label, final String key,
            boolean def) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        row.setBackground(rounded(surfaceColor, 14, borderColor));
        TextView tv = text(label, 16, textColor, false);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);
        final boolean defaultValue = def;
        final Button toggle = simpleButton(
                getBool(key, def) ? "ON" : "OFF");
        toggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
              try {
                boolean checked = !getBool(key, defaultValue);
                prefs().edit().putBoolean(key, checked).apply();
                toggle.setText(checked ? "ON" : "OFF");
                if ("darkMode".equals(key)) {
                    applyThemeColors();
                    try {
                        getWindow().setStatusBarColor(bgColor);
                        getWindow().setNavigationBarColor(bgColor);
                    } catch (Throwable ignored) {
                    }
                    buildRoot();
                    showSettings();
                } else if ("largerText".equals(key)) {
                    buildRoot();
                    showSettings();
                } else if ("keepScreenOn".equals(key)) {
                    applyWindowSettings();
                    toast(checked ? "Screen will stay on"
                            : "Screen can turn off");
                }
              } catch (Throwable e) {
                showSimpleSettings(e);
              }
            }
        });
        row.addView(toggle);
        return row;
    }

    // ---------- helpers ----------

    private void applyThemeColors() {
        boolean dark = false;
        try {
            dark = getBool("darkMode", false);
        } catch (Throwable ignored) {
        }
        if (dark) {
            bgColor = 0xFF0F172A;
            textColor = 0xFFF1F5F9;
            mutedColor = 0xFF94A3B8;
            accentColor = 0xFF60A5FA;
            borderColor = 0xFF334155;
            surfaceColor = 0xFF1E293B;
            surfaceAltColor = 0xFF1E3A5F;
            selectedColor = 0xFF1D4ED8;
        } else {
            bgColor = 0xFFF8FAFC;
            textColor = 0xFF0F172A;
            mutedColor = 0xFF64748B;
            accentColor = 0xFF3B82F6;
            borderColor = 0xFFE2E8F0;
            surfaceColor = 0xFFFFFFFF;
            surfaceAltColor = 0xFFEFF6FF;
            selectedColor = 0xFFDBEAFE;
        }
        try {
            int accent = getIntPref("accent", 0);
            int[] light = new int[] {
                    0xFF3B82F6, 0xFF16A34A, 0xFF9333EA, 0xFFEA580C, 0xFFDB2777};
            int[] darkColors = new int[] {
                    0xFF60A5FA, 0xFF4ADE80, 0xFFC084FC, 0xFFFB923C, 0xFFF472B6};
            if (accent >= 0 && accent < light.length) {
                accentColor = dark ? darkColors[accent] : light[accent];
            }
        } catch (Throwable ignored) {
        }
    }

    private int totalUnits() {
        int total = 0;
        for (int i = 0; i < Data.CATEGORIES.length; i++) {
            total += Data.CATEGORIES[i].units.length;
        }
        return total;
    }

    private String fmt(double n) {
        String out = Data.format(n, getIntPref("decimals", -1));
        if (getBool("grouping", false)) {
            out = groupNumber(out);
        }
        return out;
    }

    private String groupNumber(String value) {
        if (value == null || value.length() == 0
                || value.indexOf('e') >= 0 || value.indexOf('E') >= 0) {
            return value;
        }
        String sign = "";
        String body = value;
        if (body.startsWith("-")) {
            sign = "-";
            body = body.substring(1);
        }
        int dot = body.indexOf('.');
        String whole = dot >= 0 ? body.substring(0, dot) : body;
        String rest = dot >= 0 ? body.substring(dot) : "";
        if (whole.length() <= 3) {
            return value;
        }
        StringBuilder sb = new StringBuilder();
        int first = whole.length() % 3;
        if (first > 0) {
            sb.append(whole.substring(0, first));
        }
        for (int i = first; i < whole.length(); i += 3) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(whole.substring(i, i + 3));
        }
        return sign + sb.toString() + rest;
    }

    private void autoPasteValue() {
        try {
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData clip = cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence t = clip.getItemAt(0).getText();
                    if (t != null) {
                        String value = t.toString().trim().replace(",", "");
                        Double.parseDouble(value);
                        inputEdit.setText(value);
                        inputEdit.setSelection(value.length());
                        return;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        updateConversion(false);
    }

    private String decimalsLabel() {
        int d = getIntPref("decimals", -1);
        return d < 0 ? "Auto" : String.valueOf(d);
    }

    private TextView filterChip(String label, final boolean fav) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(18), dp(10), dp(18), dp(10));
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                favoritesOnly = fav;
                updateFilterChips();
                fillCategoryGrid(searchText);
            }
        });
        return tv;
    }

    private void updateFilterChips() {
        styleChip(chipAll, !favoritesOnly);
        styleChip(chipFav, favoritesOnly);
    }

    private void styleChip(TextView tv, boolean active) {
        if (tv == null) {
            return;
        }
        tv.setTextColor(active ? 0xFFFFFFFF : textColor);
        tv.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setBackground(rounded(active ? accentColor : surfaceColor, 999,
                active ? 0 : borderColor));
    }

    private Button quickChip(String label, final String value) {
        Button b = plainButton(label);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    if (inputEdit != null) {
                        inputEdit.setText(value);
                        inputEdit.setSelection(value.length());
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        return b;
    }

    private TextView smallAction(String label) {
        TextView tv = text(label, 13, accentColor, true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(10), dp(6), dp(10), dp(6));
        return tv;
    }

    private List<Integer> loadFavorites() {
        List<Integer> list = new ArrayList<Integer>();
        String raw = getStringPref("favorites", "");
        if (raw == null || raw.length() == 0) {
            return list;
        }
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) {
            int v = parseIntSafe(parts[i].trim(), -1);
            if (v >= 0 && v < Data.CATEGORIES.length
                    && !list.contains(Integer.valueOf(v))) {
                list.add(Integer.valueOf(v));
            }
        }
        return list;
    }

    private boolean isFavorite(int index) {
        return loadFavorites().contains(Integer.valueOf(index));
    }

    private void toggleFavorite(int index) {
        List<Integer> list = loadFavorites();
        Integer key = Integer.valueOf(index);
        boolean added;
        if (list.contains(key)) {
            list.remove(key);
            added = false;
        } else {
            list.add(key);
            added = true;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(list.get(i).intValue());
        }
        prefs().edit().putString("favorites", sb.toString()).apply();
        toast(added ? "Added to favorites" : "Removed from favorites");
    }

    private String resultText() {
        try {
            if (catIndex < 0 || catIndex >= Data.CATEGORIES.length
                    || inputEdit == null) {
                return "";
            }
            Data.Category cat = Data.CATEGORIES[catIndex];
            if (fromIndex < 0 || fromIndex >= cat.units.length
                    || toIndex < 0 || toIndex >= cat.units.length) {
                return "";
            }
            String out = outputText == null ? ""
                    : outputText.getText().toString();
            if (out.length() == 0) {
                return "";
            }
            return inputEdit.getText().toString().trim() + " "
                    + cat.units[fromIndex]
                    + " = " + out + " " + cat.units[toIndex];
        } catch (Throwable e) {
            return "";
        }
    }

    private void shareResult() {
        String text = resultText();
        if (text.length() == 0) {
            toast("Nothing to share");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(intent, "Share result"));
        } catch (Throwable e) {
            copyText(text, true);
        }
    }

    private void pasteValue() {
        try {
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData clip = cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence t = clip.getItemAt(0).getText();
                    if (t != null && t.toString().trim().length() > 0) {
                        String value = t.toString().trim();
                        inputEdit.setText(value);
                        inputEdit.setSelection(value.length());
                        return;
                    }
                }
            }
            toast("Clipboard is empty");
        } catch (Throwable e) {
            toast("Paste failed");
        }
    }

    private void saveHistoryList(List<String[]> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            String[] item = list.get(i);
            sb.append(item[0]).append('|')
                    .append(item.length > 2 ? item[2] : "0")
                    .append('|').append(item[1]);
        }
        prefs().edit().putString("history", sb.toString()).apply();
    }

    private void deleteHistoryAt(int position) {
        List<String[]> list = loadHistory();
        if (position >= 0 && position < list.size()) {
            list.remove(position);
            saveHistoryList(list);
        }
    }

    private boolean isAllDigits(String s) {
        if (s == null || s.length() == 0) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private String formatTime(String millisText) {
        try {
            long millis = Long.parseLong(millisText);
            if (millis <= 0) {
                return "";
            }
            return new SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
                    .format(new Date(millis));
        } catch (Exception e) {
            return "";
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("all_converters", Context.MODE_PRIVATE);
    }

    private boolean getBool(String key, boolean def) {
        try {
            return prefs().getBoolean(key, def);
        } catch (Throwable e) {
            return def;
        }
    }

    private int getIntPref(String key, int def) {
        try {
            return prefs().getInt(key, def);
        } catch (Throwable e) {
            return def;
        }
    }

    private String getStringPref(String key, String def) {
        try {
            String v = prefs().getString(key, def);
            return v == null ? def : v;
        } catch (Throwable e) {
            return def;
        }
    }

    private void copyText(String text, boolean showToast) {
        if (text == null || text.length() == 0) {
            if (showToast) {
                toast("Nothing to copy");
            }
            return;
        }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("result", text));
            }
            if (showToast) {
                toast("Copied: " + text);
            }
        } catch (Throwable e) {
            if (showToast) {
                toast(text);
            }
        }
    }

    private void toast(String msg) {
        try {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private int parseIntSafe(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return def;
        }
    }

    private int dp(int value) {
        try {
            return (int) (value * getResources()
                    .getDisplayMetrics().density + 0.5f);
        } catch (Throwable e) {
            return value * 2;
        }
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        float scale = 1f;
        try {
            if (getBool("largerText", false)) {
                scale = 1.18f;
            }
        } catch (Throwable ignored) {
        }
        tv.setTextSize(size * scale);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return tv;
    }

    private Button plainButton(String s) {
        Button b = new Button(this);
        b.setText(s);
        float scale = 1f;
        try {
            if (getBool("largerText", false)) {
                scale = 1.15f;
            }
        } catch (Throwable ignored) {
        }
        b.setTextSize(15 * scale);
        b.setTextColor(textColor);
        b.setBackground(rounded(surfaceColor, 999, borderColor));
        b.setPadding(dp(20), dp(10), dp(20), dp(10));
        return b;
    }

    private View spacer(int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return v;
    }

    private View spacerWidth(int widthDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                dp(widthDp), LinearLayout.LayoutParams.WRAP_CONTENT));
        return v;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            d.setStroke(dp(1), strokeColor);
        }
        return d;
    }

    private GradientDrawable gradient(int color1, int color2, int radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[] {color1, color2});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    static class Data {


    public static class Category {
        public final String title;
        public final String desc;
        public final String keywords;
        public final String badge;
        public final int color1;
        public final int color2;
        public final String[] units;
        public final double[] factors;

        public Category(String title, String desc, String keywords, String badge,
                        int color1, int color2, String[] units, double[] factors) {
            this.title = title;
            this.desc = desc;
            this.keywords = keywords;
            this.badge = badge;
            this.color1 = color1;
            this.color2 = color2;
            this.units = units;
            this.factors = factors;
        }
    }

    // 38 categories: original 8 first, then 30 new.
    public static final Category[] CATEGORIES = new Category[] {
        new Category("Length", "Meter, km, mile and more", "distance height width meter kilometre mile foot inch", "m", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Meter", "Kilometer", "Centimeter", "Millimeter", "Micrometer", "Nanometer", "Mile", "Yard", "Foot", "Inch", "Nautical Mile", "Light Year", "Astronomical Unit"},
            new double[] {1, 1000, 0.01, 0.001, 1e-06, 1e-09, 1609.344, 0.9144, 0.3048, 0.0254, 1852, 9460730472580800.0, 149597870700.0}),
        new Category("Weight", "Kg, gram, pound and more", "mass kilogram gram pound ounce tonne carat", "kg", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Kilogram", "Gram", "Milligram", "Microgram", "Tonne", "Short Ton", "Long Ton", "Pound", "Ounce", "Stone", "Carat", "Quintal"},
            new double[] {1, 0.001, 1e-06, 1e-09, 1000, 907.18474, 1016.0469088, 0.45359237, 0.028349523125, 6.35029318, 0.0002, 100}),
        new Category("Temperature", "Celsius, Fahrenheit, Kelvin, Rankine", "celsius fahrenheit kelvin rankine hot cold degree", "\u00b0C", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Celsius", "Fahrenheit", "Kelvin", "Rankine"},
            new double[] {1, 1, 1, 1}),
        new Category("Area", "Sq meter, acre, hectare", "square acre hectare land plot", "m2", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Square Meter", "Square Kilometer", "Square Centimeter", "Square Millimeter", "Hectare", "Acre", "Square Foot", "Square Inch", "Square Yard", "Square Mile"},
            new double[] {1, 1000000, 0.0001, 1e-06, 10000, 4046.8564224, 0.09290304, 0.00064516, 0.83612736, 2589988.110336}),
        new Category("Volume", "Liter, gallon, cup and more", "litre gallon cup cubic capacity", "L", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Liter", "Milliliter", "Cubic Meter", "Cubic Centimeter", "Cubic Inch", "Cubic Foot", "Gallon (US)", "Gallon (UK)", "Pint (US)", "Cup (US)", "Fluid Ounce (US)", "Barrel (Oil)"},
            new double[] {1, 0.001, 1000, 0.001, 0.016387064, 28.316846592, 3.785411784, 4.54609, 0.473176473, 0.2365882365, 0.0295735295625, 158.987294928}),
        new Category("Speed", "Km/h, mph, knot and more", "velocity kmh mph knot mach fast", "m/s", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Meter/Second", "Kilometer/Hour", "Mile/Hour", "Knot", "Foot/Second", "Centimeter/Second", "Mach (approx)"},
            new double[] {1, 0.2777777778, 0.44704, 0.5144444444, 0.3048, 0.01, 340.29}),
        new Category("Time", "Second, hour, day and more", "second minute hour day week year duration", "s", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Second", "Millisecond", "Microsecond", "Nanosecond", "Minute", "Hour", "Day", "Week", "Month (Avg)", "Year (Avg)", "Decade", "Century"},
            new double[] {1, 0.001, 1e-06, 1e-09, 60, 3600, 86400, 604800, 2629746, 31556952, 315569520, 3155695200.0}),
        new Category("Data", "Byte, KB, MB, GB and more", "storage byte kilobyte megabyte gigabyte terabyte bit", "B", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Byte", "Bit", "Kilobyte", "Megabyte", "Gigabyte", "Terabyte", "Petabyte", "Kibibyte", "Mebibyte", "Gibibyte", "Tebibyte"},
            new double[] {1, 0.125, 1000, 1000000, 1000000000.0, 1000000000000.0, 1000000000000000.0, 1024, 1048576, 1073741824.0, 1099511627776.0}),
        new Category("Energy", "Joule, calorie, kWh and more", "joule calorie kilowatt hour btu heat work", "J", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Joule", "Kilojoule", "Megajoule", "Calorie", "Kilocalorie", "Watt-hour", "Kilowatt-hour", "BTU", "Electronvolt", "Foot-pound"},
            new double[] {1, 1000, 1000000, 4.184, 4184, 3600, 3600000, 1055.05585262, 1.602176634e-19, 1.3558179483314003}),
        new Category("Power", "Watt, kilowatt, horsepower", "watt kilowatt horsepower hp engine motor", "W", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Watt", "Milliwatt", "Kilowatt", "Megawatt", "Horsepower (Mechanical)", "Horsepower (Metric)", "BTU/Hour"},
            new double[] {1, 0.001, 1000, 1000000, 745.6998715822702, 735.49875, 0.2930710701722222}),
        new Category("Pressure", "Pascal, bar, psi and more", "pascal bar psi atmosphere mmhg tyre tire", "Pa", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Pascal", "Kilopascal", "Megapascal", "Bar", "Millibar", "Atmosphere", "PSI", "mmHg", "Torr", "Inch of Mercury"},
            new double[] {1, 1000, 1000000, 100000, 100, 101325, 6894.757293168, 133.322387415, 133.32236842105263, 3386.388640341}),
        new Category("Force", "Newton, pound-force and more", "newton dyne pound force thrust", "N", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Newton", "Kilonewton", "Dyne", "Pound-force", "Kilogram-force", "Ounce-force"},
            new double[] {1, 1000, 1e-05, 4.4482216152605, 9.80665, 0.2780138509537812}),
        new Category("Torque", "Newton-meter, pound-foot", "torque newton meter pound foot wrench", "N\u00b7m", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Newton-meter", "Kilonewton-meter", "Pound-foot", "Pound-inch", "Kilogram-meter", "Dyne-centimeter"},
            new double[] {1, 1000, 1.3558179483314003, 0.1129848290276167, 9.80665, 1e-07}),
        new Category("Angle", "Degree, radian, gradian", "degree radian gradian revolution arc", "\u00b0", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Degree", "Radian", "Gradian", "Revolution", "Arcminute", "Arcsecond", "Milliradian"},
            new double[] {1, 57.29577951308232, 0.9, 360, 0.016666666666666666, 0.0002777777777777778, 0.05729577951308232}),
        new Category("Frequency", "Hertz, kilohertz, RPM", "hertz khz mhz ghz rpm cycle", "Hz", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Hertz", "Kilohertz", "Megahertz", "Gigahertz", "Terahertz", "RPM", "Radian/Second"},
            new double[] {1, 1000, 1000000, 1000000000.0, 1000000000000.0, 0.016666666666666666, 0.15915494309189535}),
        new Category("Density", "Kg/m3, g/cm3 and more", "density gram cubic kilogram litre", "kg/m3", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Kilogram/Cubic Meter", "Gram/Cubic Centimeter", "Kilogram/Liter", "Gram/Liter", "Pound/Cubic Foot", "Pound/Gallon (US)", "Ounce/Cubic Inch"},
            new double[] {1, 1000, 1000, 1, 16.01846337396014, 119.82642731689666, 1729.9940443876953}),
        new Category("Acceleration", "m/s2, g-force and more", "acceleration gravity g force velocity change", "m/s2", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Meter/Second Squared", "Kilometer/Hour/Second", "Foot/Second Squared", "Inch/Second Squared", "Standard Gravity (g)", "Galileo"},
            new double[] {1, 0.2777777778, 0.3048, 0.0254, 9.80665, 0.01}),
        new Category("Flow Rate", "Liter/second, gallon/minute", "flow litre gallon cubic pump rate", "L/s", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Liter/Second", "Liter/Minute", "Cubic Meter/Second", "Cubic Meter/Hour", "Gallon (US)/Minute", "Gallon (US)/Hour", "Cubic Foot/Second"},
            new double[] {1, 0.016666666666666666, 1000, 0.2777777777777778, 0.06309019639999999, 0.0010515032733333333, 28.316846592}),
        new Category("Fuel Economy", "km/L, L/100km, MPG", "fuel mileage petrol diesel mpg kmpl consumption", "km/L", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Kilometer/Liter", "Liter/100km", "Mile/Gallon (US)", "Mile/Gallon (UK)", "Mile/Liter"},
            new double[] {1, 1, 1, 1, 1}),
        new Category("Electric Current", "Ampere, milliampere", "ampere amp current milliamp electric", "A", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Ampere", "Milliampere", "Microampere", "Nanoampere", "Kiloampere"},
            new double[] {1, 0.001, 1e-06, 1e-09, 1000}),
        new Category("Voltage", "Volt, millivolt, kilovolt", "volt voltage millivolt kilovolt electric potential", "V", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Volt", "Millivolt", "Microvolt", "Kilovolt", "Megavolt"},
            new double[] {1, 0.001, 1e-06, 1000, 1000000}),
        new Category("Resistance", "Ohm, kiloohm, megaohm", "ohm resistance kiloohm megaohm resistor", "\u03a9", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Ohm", "Milliohm", "Kiloohm", "Megaohm", "Gigaohm"},
            new double[] {1, 0.001, 1000, 1000000, 1000000000.0}),
        new Category("Capacitance", "Farad, microfarad, picofarad", "farad capacitor microfarad picofarad", "F", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Farad", "Millifarad", "Microfarad", "Nanofarad", "Picofarad"},
            new double[] {1, 0.001, 1e-06, 1e-09, 1e-12}),
        new Category("Inductance", "Henry, millihenry, microhenry", "henry inductor millihenry coil", "H", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Henry", "Millihenry", "Microhenry", "Nanohenry", "Kilohenry"},
            new double[] {1, 0.001, 1e-06, 1e-09, 1000}),
        new Category("Electric Charge", "Coulomb, ampere-hour, mAh", "coulomb charge battery mah ampere hour", "C", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Coulomb", "Millicoulomb", "Microcoulomb", "Ampere-hour", "Milliampere-hour", "Elementary Charge"},
            new double[] {1, 0.001, 1e-06, 3600, 3.6, 1.602176634e-19}),
        new Category("Magnetic Field", "Tesla, gauss, millitesla", "tesla gauss magnetic field magnet", "T", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Tesla", "Millitesla", "Microtesla", "Nanotesla", "Gauss", "Kilogauss"},
            new double[] {1, 0.001, 1e-06, 1e-09, 0.0001, 0.1}),
        new Category("Magnetic Flux", "Weber, maxwell and more", "weber maxwell magnetic flux", "Wb", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Weber", "Milliweber", "Microweber", "Maxwell", "Kiloweber"},
            new double[] {1, 0.001, 1e-06, 1e-08, 1000}),
        new Category("Illuminance", "Lux, foot-candle and more", "lux light brightness foot candle illumination", "lx", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Lux", "Millilux", "Kilolux", "Foot-candle", "Phot"},
            new double[] {1, 0.001, 1000, 10.763910416709722, 10000}),
        new Category("Luminance", "Nit, foot-lambert and more", "nit luminance brightness screen candela", "cd/m2", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Nit (cd/m2)", "Candela/Square Centimeter", "Foot-lambert", "Lambert"},
            new double[] {1, 10000, 3.426259099635391, 3183.098861837907}),
        new Category("Data Transfer Rate", "Mbps, Gbps, MB/s and more", "internet speed mbps gbps bandwidth download upload", "bps", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Bit/Second", "Kilobit/Second", "Megabit/Second", "Gigabit/Second", "Byte/Second", "Kilobyte/Second", "Megabyte/Second", "Gigabyte/Second"},
            new double[] {1, 1000, 1000000, 1000000000.0, 8, 8000, 8000000, 8000000000.0}),
        new Category("Cooking", "Cup, tablespoon, teaspoon", "cooking kitchen cup tablespoon teaspoon recipe", "ml", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Milliliter", "Liter", "Teaspoon (US)", "Tablespoon (US)", "Fluid Ounce (US)", "Cup (US)", "Pint (US)", "Quart (US)", "Gallon (US)"},
            new double[] {1, 1000, 4.92892159375, 14.78676478125, 29.5735295625, 236.5882365, 473.176473, 946.352946, 3785.411784}),
        new Category("Typography", "Pixel, point, pica, em", "pixel point pica css font size em rem", "px", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Pixel", "Point", "Pica", "Inch", "Centimeter", "Millimeter", "Em (16px base)"},
            new double[] {1, 1.3333333333333333, 16, 96, 37.79527559055118, 3.7795275590551185, 16}),
        new Category("Dynamic Viscosity", "Pascal-second, poise, cP", "viscosity poise centipoise fluid thick", "Pa\u00b7s", 0xFFFED7AA, 0xFFFB923C,
            new String[] {"Pascal-second", "Millipascal-second", "Poise", "Centipoise", "Pound/Foot-second"},
            new double[] {1, 0.001, 0.1, 0.001, 1.4881639435695542}),
        new Category("Angular Velocity", "Rad/s, deg/s, RPM", "angular velocity radian degree revolution rotation spin", "rad/s", 0xFFFBCFE8, 0xFFFB7185,
            new String[] {"Radian/Second", "Degree/Second", "Revolution/Second", "Revolution/Minute", "Degree/Minute"},
            new double[] {1, 0.017453292519943295, 6.283185307179586, 0.10471975511965977, 0.0002908882086657216}),
        new Category("Solid Angle", "Steradian, square degree", "steradian solid angle square degree spat", "sr", 0xFF99F6E4, 0xFF2DD4BF,
            new String[] {"Steradian", "Millisteradian", "Square Degree", "Square Arcminute", "Spat"},
            new double[] {1, 0.001, 0.00030461741978670857, 8.46159499497222e-08, 12.566370614359172}),
        new Category("Concentration", "Mol/L, mmol/L and more", "molar concentration mole litre chemistry solution", "mol/L", 0xFFE9D5FF, 0xFFC084FC,
            new String[] {"Mole/Liter", "Millimole/Liter", "Micromole/Liter", "Mole/Cubic Meter", "Millimole/Cubic Meter"},
            new double[] {1, 0.001, 1e-06, 0.001, 1e-06}),
        new Category("Radiation Dose", "Gray, rad, sievert, rem (approx)", "gray sievert rad rem radiation dose", "Gy", 0xFFA7F3D0, 0xFF6EE7B7,
            new String[] {"Gray", "Milligray", "Rad", "Sievert", "Millisievert", "Rem"},
            new double[] {1, 0.001, 0.01, 1, 0.001, 0.01}),
        new Category("Radioactivity", "Becquerel, curie and more", "becquerel curie radioactivity decay", "Bq", 0xFFBFDBFE, 0xFFA78BFA,
            new String[] {"Becquerel", "Kilobecquerel", "Megabecquerel", "Gigabecquerel", "Curie", "Millicurie", "Microcurie"},
            new double[] {1, 1000, 1000000, 1000000000.0, 37000000000.0, 37000000, 37000})
    };

    public static double convert(int catIndex, double value, int from, int to) {
        Category cat = CATEGORIES[catIndex];
        if ("Temperature".equals(cat.title)) {
            // units: 0 Celsius, 1 Fahrenheit, 2 Kelvin, 3 Rankine
            double celsius;
            if (from == 0) {
                celsius = value;
            } else if (from == 1) {
                celsius = (value - 32) * 5 / 9;
            } else if (from == 2) {
                celsius = value - 273.15;
            } else {
                celsius = value * 5 / 9 - 273.15;
            }
            if (to == 0) {
                return celsius;
            } else if (to == 1) {
                return celsius * 9 / 5 + 32;
            } else if (to == 2) {
                return celsius + 273.15;
            } else {
                return (celsius + 273.15) * 9 / 5;
            }
        }
        if ("Fuel Economy".equals(cat.title)) {
            // units: 0 km/L, 1 L/100km, 2 MPG (US), 3 MPG (UK), 4 mile/L
            double mpgUsToKmPerLiter = 1.609344 / 3.785411784;
            double mpgUkToKmPerLiter = 1.609344 / 4.54609;
            double kmPerLiter;
            if (from == 0) {
                kmPerLiter = value;
            } else if (from == 1) {
                kmPerLiter = 100 / value;
            } else if (from == 2) {
                kmPerLiter = value * mpgUsToKmPerLiter;
            } else if (from == 3) {
                kmPerLiter = value * mpgUkToKmPerLiter;
            } else {
                kmPerLiter = value * 1.609344;
            }
            if (to == 0) {
                return kmPerLiter;
            } else if (to == 1) {
                return 100 / kmPerLiter;
            } else if (to == 2) {
                return kmPerLiter / mpgUsToKmPerLiter;
            } else if (to == 3) {
                return kmPerLiter / mpgUkToKmPerLiter;
            } else {
                return kmPerLiter / 1.609344;
            }
        }
        return value * cat.factors[from] / cat.factors[to];
    }

    public static String format(double n) {
        return format(n, -1);
    }

    public static String format(double n, int decimals) {
        if (Double.isNaN(n) || Double.isInfinite(n)) {
            return "";
        }
        double a = Math.abs(n);
        if (decimals >= 0) {
            if (a >= 1e15 || (a > 0 && a < Math.pow(10, -decimals) / 2)) {
                return String.format(Locale.US, "%.6e", n);
            }
            return String.format(Locale.US, "%." + decimals + "f", n);
        }
        if (n == 0) {
            return "0";
        }
        if (a >= 1e15 || a < 1e-7) {
            return String.format(Locale.US, "%.6e", n);
        }
        String s = String.format(Locale.US, "%.8f", n);
        if (s.indexOf('.') >= 0) {
            while (s.endsWith("0")) {
                s = s.substring(0, s.length() - 1);
            }
            if (s.endsWith(".")) {
                s = s.substring(0, s.length() - 1);
            }
        }
        return s;
    }
    }
}
