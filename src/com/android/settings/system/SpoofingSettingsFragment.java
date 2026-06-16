/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.system;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemProperties;
import android.provider.SearchIndexableResource;

import androidx.annotation.NonNull;

import com.android.settings.R;
import com.android.settings.custom.preference.SystemPropertySwitchPreference;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.system.spoofing.DeviceUtils;
import com.android.settingslib.search.SearchIndexable;

import java.util.Arrays;
import java.util.List;

@SearchIndexable
public class SpoofingSettingsFragment extends DashboardFragment {
    private static final String TAG = "SpoofingSettingsFrag";

    private static final String KEY_LAUNCHER_SEARCH_BAR = "persist.sys.velvet.force_onesearch";

    private static final String VELVET_PACKAGE = "com.google.android.googlequicksearchbox";
    private static final String VELVET_NEW_SEARCH_CLASS = VELVET_PACKAGE + ".OneSearchAimActivity";
    private static final String VELVET_ONESEARCH_COMPONENT = VELVET_PACKAGE + "/" + VELVET_NEW_SEARCH_CLASS;

    private SystemPropertySwitchPreference mSearchBar;

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.spoofing_settings;
    }

    @Override
    public void onViewCreated(@NonNull android.view.View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mSearchBar = findPreference(KEY_LAUNCHER_SEARCH_BAR);
        if (mSearchBar != null) {
            mSearchBar.setChecked(isOneSearchAimActivityEnabled(getContext())
                    && SystemProperties.getBoolean(KEY_LAUNCHER_SEARCH_BAR, false));
            mSearchBar.setOnPreferenceClickListener(pref -> {
                boolean enabled = mSearchBar.isChecked();
                DeviceUtils.setComponentEnabled(getContext(), VELVET_ONESEARCH_COMPONENT, enabled);
                return false;
            });
        }
    }

    private static boolean isOneSearchAimActivityEnabled(Context context) {
        return DeviceUtils.isActivityEnabled(context, VELVET_ONESEARCH_COMPONENT);
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {
                @Override
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        Context context, boolean enabled) {
                    final SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = R.xml.spoofing_settings;
                    return Arrays.asList(sir);
                }
            };
}
