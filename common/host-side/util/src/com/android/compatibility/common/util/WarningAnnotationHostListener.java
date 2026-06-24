/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.compatibility.common.util;

import com.android.tradefed.device.metric.BaseDeviceMetricCollector;
import com.android.tradefed.device.metric.DeviceMetricData;
import com.android.tradefed.result.TestDescription;
import com.android.tradefed.util.proto.TfMetricProtoUtil;

import com.google.common.annotations.VisibleForTesting;

/**
 * A host-side listener that collects the WarningForApproval annotation from tests and saves it as a
 * metric `WarningForApproval: category`.
 */
public class WarningAnnotationHostListener extends BaseDeviceMetricCollector {

    @VisibleForTesting static final String WARNING_METRIC_KEY = "WarningForApproval";

    @Override
    public void onTestFail(DeviceMetricData testData, TestDescription test) {
        WarningForApproval warning = test.getAnnotation(WarningForApproval.class);
        if (warning == null) {
            try {
                Class<?> clazz = Class.forName(test.getClassName());
                warning = clazz.getAnnotation(WarningForApproval.class);
            } catch (ClassNotFoundException | LinkageError e) {
                // Ignore, this might be a device test where the class is not available on the host.
                // The WarningAnnotationDeviceListener should handle sending the metric instead.
            }
        }
        if (warning != null) {
            String category = warning.category();
            testData.addMetric(
                    WARNING_METRIC_KEY, TfMetricProtoUtil.stringToMetric(category).toBuilder());
        }
    }
}
