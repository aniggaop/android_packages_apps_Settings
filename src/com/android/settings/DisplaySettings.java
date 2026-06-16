/*
 * Copyright (C) 2010 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings;

import android.app.AlertDialog;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.custom.preference.SecureSettingSwitchPreference;
import com.android.settings.custom.preference.SystemSettingSwitchPreference;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.display.BrightnessLevelPreferenceController;
import com.android.settings.display.CameraGesturePreferenceController;
import com.android.settings.display.DisplayScreen;
import com.android.settings.display.LiftToWakePreferenceController;
import com.android.settings.display.PocketJudgePreferenceController;
import com.android.settings.display.ShowOperatorNamePreferenceController;
import com.android.settings.display.TapToWakePreferenceController;
import com.android.settings.display.EnableBlursPreferenceController;
import com.android.settings.display.ThemePreferenceController;
import com.android.settings.display.VrDisplayPreferenceController;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import com.android.internal.lineage.hardware.LineageHardwareManager;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class DisplaySettings extends DashboardFragment implements Preference.OnPreferenceChangeListener {
    private static final String TAG = "DisplaySettings";

    private static final String KEY_HIGH_TOUCH_POLLING_RATE = "high_touch_polling_rate_enable";
    private static final String KEY_HIGH_TOUCH_SENSITIVITY = "high_touch_sensitivity_enable";
    private static final String KEY_MEDIA_WAVEFORM_SEEKBAR = "media_waveform_seekbar";
    private static final String KEY_MEDIA_SQUIGGLE_ANIMATION = "media_squiggle_animation";
    private static final String KEY_SINGLE_QS_TONE_ENABLED = "single_qs_tone_enabled";

    private SystemSettingSwitchPreference mMediaWaveformSeekBar;
    private SecureSettingSwitchPreference mMediaSquiggleAnimation;
    private SystemSettingSwitchPreference mSingleQsToneEnabled;

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DISPLAY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.display_settings;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);

        mMediaWaveformSeekBar = findPreference(KEY_MEDIA_WAVEFORM_SEEKBAR);
        if (mMediaWaveformSeekBar != null) {
            mMediaWaveformSeekBar.setOnPreferenceChangeListener(this);
        }

        mMediaSquiggleAnimation = findPreference(KEY_MEDIA_SQUIGGLE_ANIMATION);
        if (mMediaSquiggleAnimation != null) {
            mMediaSquiggleAnimation.setOnPreferenceChangeListener(this);
        }

        mSingleQsToneEnabled = (SystemSettingSwitchPreference) findPreference(KEY_SINGLE_QS_TONE_ENABLED);
        if (mSingleQsToneEnabled != null) {
            mSingleQsToneEnabled.setOnPreferenceChangeListener(this);
        }

        updateSquiggleAnimationVisibility(null);
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle());
    }

    @Override
    public int getHelpResource() {
        return R.string.help_uri_display;
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new CameraGesturePreferenceController(context));
        controllers.add(new LiftToWakePreferenceController(context));
        controllers.add(new PocketJudgePreferenceController(context));
        controllers.add(new TapToWakePreferenceController(context));
        controllers.add(new EnableBlursPreferenceController(context));
        controllers.add(new VrDisplayPreferenceController(context));
        controllers.add(new ShowOperatorNamePreferenceController(context));
        controllers.add(new ThemePreferenceController(context));
        controllers.add(new BrightnessLevelPreferenceController(context, lifecycle));
        return controllers;
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mMediaWaveformSeekBar) {
            updateSquiggleAnimationVisibility((Boolean) newValue);
            showSystemUiRestartDialog();
            return true;
        } else if (preference == mMediaSquiggleAnimation) {
            showSystemUiRestartDialog();
            return true;
        } else if (preference == mSingleQsToneEnabled) {
	    showSystemUiRestartDialog();
            return true;
	}
        return false;
    }

    private void updateSquiggleAnimationVisibility(@Nullable Boolean newValue) {
        if (mMediaSquiggleAnimation == null || getContext() == null) {
            return;
        }

        final boolean waveformEnabled;
        if (newValue != null) {
            waveformEnabled = newValue;
        } else {
            waveformEnabled = Settings.System.getInt(getContext().getContentResolver(),
                    Settings.System.MEDIA_WAVEFORM_SEEKBAR, 1) == 1;
        }

        mMediaSquiggleAnimation.setVisible(!waveformEnabled);
        mMediaSquiggleAnimation.setEnabled(!waveformEnabled);
    }

    private void showSystemUiRestartDialog() {
        if (getContext() == null) {
            return;
        }
        com.android.settings.lockscreen.SystemUtilsNew.showSystemUiRestartDialog(getContext());
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.display_settings) {

                @Override
                public List<String> getNonIndexableKeys(Context context) {
                    List<String> keys = super.getNonIndexableKeys(context);
                    LineageHardwareManager hardware = LineageHardwareManager.getInstance(context);
                    if (!hardware.isSupported(
                            LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE)) {
                        keys.add(KEY_HIGH_TOUCH_POLLING_RATE);
                    }
                    if (!hardware.isSupported(
                            LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY)) {
                        keys.add(KEY_HIGH_TOUCH_SENSITIVITY);
                    }

                    boolean waveformEnabled = Settings.System.getInt(context.getContentResolver(),
                            Settings.System.MEDIA_WAVEFORM_SEEKBAR, 1) == 1;
                    if (waveformEnabled) {
                        keys.add(KEY_MEDIA_SQUIGGLE_ANIMATION);
                    }
                    return keys;
                }

                @Override
                public List<AbstractPreferenceController> createPreferenceControllers(
                        Context context) {
                    return buildPreferenceControllers(context, null);
                }
            };

    @Override
    public @Nullable String getPreferenceScreenBindingKey(@NonNull Context context) {
        return DisplayScreen.KEY;
    }
}
