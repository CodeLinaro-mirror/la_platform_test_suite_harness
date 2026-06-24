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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.invoker.IInvocationContext;
import com.android.tradefed.metrics.proto.MetricMeasurement.Metric;
import com.android.tradefed.result.ITestInvocationListener;
import com.android.tradefed.result.TestDescription;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import java.util.ArrayList;
import java.util.HashMap;

/** Tests for {@link WarningAnnotationHostListener}. */
@RunWith(JUnit4.class)
public class WarningAnnotationHostListenerTest {

    private WarningAnnotationHostListener mListener;
    private HashMap<String, Metric> mTestMetrics;
    private IInvocationContext mContext;

    @Before
    public void setUp() throws Exception {
        mListener = new WarningAnnotationHostListener();
        mTestMetrics = new HashMap<>();
        mContext = mock(IInvocationContext.class);
        when(mContext.getDevices()).thenReturn(new ArrayList<ITestDevice>());
        mListener.init(mContext, mock(ITestInvocationListener.class));
    }

    /** Dummy annotated method. */
    @SuppressWarnings("unused")
    @WarningForApproval(category = "unittest")
    private void annotatedMethod() {}

    /** Dummy non-annotated method. */
    @SuppressWarnings("unused")
    private void nonAnnotatedMethod() {}

    /** Dummy class with class-level annotation. */
    @WarningForApproval(category = "class-level")
    private static class ClassAnnotatedTest {
        /** Dummy method. */
        @SuppressWarnings("unused")
        private void method() {}
    }

    @Test
    public void testCollectsAnnotation() throws Exception {
        TestDescription test =
                new TestDescription(
                        WarningAnnotationHostListenerTest.class.getName(),
                        "annotatedMethod",
                        WarningAnnotationHostListenerTest.class
                                .getDeclaredMethod("annotatedMethod")
                                .getAnnotations());

        mListener.testStarted(test);
        mListener.testFailed(test, "failure");
        mListener.testEnded(test, mTestMetrics);

        assertTrue(
                "Metric WarningForApproval should be collected",
                mTestMetrics.containsKey(WarningAnnotationHostListener.WARNING_METRIC_KEY));
        assertEquals(
                "unittest",
                mTestMetrics
                        .get(WarningAnnotationHostListener.WARNING_METRIC_KEY)
                        .getMeasurements()
                        .getSingleString());
    }

    @Test
    public void testDoesNotCollectWhenNoAnnotation() throws Exception {
        TestDescription test =
                new TestDescription(
                        WarningAnnotationHostListenerTest.class.getName(),
                        "nonAnnotatedMethod",
                        WarningAnnotationHostListenerTest.class
                                .getDeclaredMethod("nonAnnotatedMethod")
                                .getAnnotations());

        mListener.testStarted(test);
        mListener.testFailed(test, "failure");
        mListener.testEnded(test, mTestMetrics);

        assertTrue("Metric should be empty", mTestMetrics.isEmpty());
    }

    @Test
    public void testCollectsClassAnnotation() throws Exception {
        TestDescription test =
                new TestDescription(
                        ClassAnnotatedTest.class.getName(),
                        "method",
                        ClassAnnotatedTest.class.getDeclaredMethod("method").getAnnotations());

        mListener.testStarted(test);
        mListener.testFailed(test, "failure");
        mListener.testEnded(test, mTestMetrics);

        assertTrue(
                "Metric WarningForApproval should be collected",
                mTestMetrics.containsKey(WarningAnnotationHostListener.WARNING_METRIC_KEY));
        assertEquals(
                "class-level",
                mTestMetrics
                        .get(WarningAnnotationHostListener.WARNING_METRIC_KEY)
                        .getMeasurements()
                        .getSingleString());
    }

    @Test
    public void testDoesNotCollectWhenTestPasses() throws Exception {
        TestDescription test =
                new TestDescription(
                        WarningAnnotationHostListenerTest.class.getName(),
                        "annotatedMethod",
                        WarningAnnotationHostListenerTest.class
                                .getDeclaredMethod("annotatedMethod")
                                .getAnnotations());

        mListener.testStarted(test);
        // Do NOT call testFailed, simulating a passing test
        mListener.testEnded(test, mTestMetrics);

        assertTrue("Metric should be empty", mTestMetrics.isEmpty());
    }
}
