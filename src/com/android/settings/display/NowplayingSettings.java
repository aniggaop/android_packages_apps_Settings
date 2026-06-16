/*
 * Copyright (C) 2024-2025 Lunaris AOSP
 * Copyright (C) 2026 kenway214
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

package com.android.settings.display;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class NowplayingSettings extends DashboardFragment implements
        Preference.OnPreferenceChangeListener {

    private static final String TAG = "NowplayingSettings";
    private static final String KEY_USE_COMPACT_STYLE = "nowplaying_use_compact_style";
    private static final String KEY_ARTIST_TEXT_SIZE = "nowplaying_artist_text_size";

    private Preference mCompactStylePref;
    private Preference mArtistTextSizePref;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mCompactStylePref = findPreference(KEY_USE_COMPACT_STYLE);
        mArtistTextSizePref = findPreference(KEY_ARTIST_TEXT_SIZE);

        if (mCompactStylePref != null) {
            mCompactStylePref.setOnPreferenceChangeListener(this);
        }

        updateArtistTextSizeVisibility();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference.getKey().equals(KEY_USE_COMPACT_STYLE)) {
            boolean isCompactEnabled = (Boolean) newValue;
            updateArtistTextSizeVisibility(isCompactEnabled);
            return true;
        }
        return true;
    }

    private void updateArtistTextSizeVisibility() {
        boolean isCompactEnabled = Settings.System.getInt(
                getContentResolver(), KEY_USE_COMPACT_STYLE, 0) == 1;
        updateArtistTextSizeVisibility(isCompactEnabled);
    }

    private void updateArtistTextSizeVisibility(boolean isCompactEnabled) {
        if (mArtistTextSizePref != null) {
            mArtistTextSizePref.setVisible(!isCompactEnabled);
        }
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.nowplaying_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_LOCK_SCREEN_PREFERENCES;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.nowplaying_settings) {
                @Override
                public List<String> getNonIndexableKeys(Context context) {
                    List<String> keys = super.getNonIndexableKeys(context);
                    if (keys == null) {
                        keys = new ArrayList<>();
                    }
                    boolean isCompactEnabled = Settings.System.getInt(
                            context.getContentResolver(), KEY_USE_COMPACT_STYLE, 0) == 1;
                    if (isCompactEnabled) {
                        keys.add(KEY_ARTIST_TEXT_SIZE);
                    }
                    return keys;
                }
            };
}
