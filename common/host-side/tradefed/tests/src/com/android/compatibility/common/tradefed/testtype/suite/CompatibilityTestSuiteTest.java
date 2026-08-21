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
package com.android.compatibility.common.tradefed.testtype.suite;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.android.tradefed.build.BuildInfo;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.config.OptionSetter;
import com.android.tradefed.testtype.suite.BaseTestSuite;
import com.android.tradefed.util.FileUtil;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import java.io.File;
import java.util.Set;

/** Unit tests for {@link CompatibilityTestSuite}. */
@RunWith(JUnit4.class)
@SuppressWarnings("StringConcatToTextBlock")
public class CompatibilityTestSuiteTest {

    private CompatibilityTestSuite mSuite;
    private File mRootDir;
    private File mSubPlansDir;
    private File mTestsDir;
    private IBuildInfo mBuildInfo;

    @Before
    public void setUp() throws Exception {
        mRootDir = FileUtil.createTempDir("cts_test_root");
        File androidCts = new File(mRootDir, "android-cts");
        mSubPlansDir = new File(androidCts, "subplans");
        mSubPlansDir.mkdirs();
        mTestsDir = new File(androidCts, "testcases");
        mTestsDir.mkdirs();

        mBuildInfo = new BuildInfo();
        mBuildInfo.setFile("subplans", mSubPlansDir, "v1");
        mBuildInfo.setFile("testcases", mTestsDir, "v1");
        mBuildInfo.addBuildAttribute("toolsdir", new File(androidCts, "tools").getAbsolutePath());

        mSuite = new CompatibilityTestSuite();
        mSuite.setBuild(mBuildInfo);
    }

    @After
    public void tearDown() {
        FileUtil.recursiveDelete(mRootDir);
    }

    @Test
    public void testSubPlan_defaultInLocalRetry() throws Exception {
        File subPlanFile = new File(mSubPlansDir, "test-subplan.xml");
        String xml =
                String.join(
                        "\n",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                        "<SubPlan version=\"2.0\">",
                        "  <Entry include=\"CtsCameraTestCases\" />",
                        "  <Entry exclude=\"CtsSecurityTestCases\" />",
                        "</SubPlan>");
        FileUtil.writeToFile(xml, subPlanFile);

        OptionSetter setter = new OptionSetter(mSuite);
        setter.setOptionValue(BaseTestSuite.SUBPLAN_OPTION, "test-subplan");

        mSuite.setupFilters(mTestsDir);

        Set<String> includes = mSuite.getIncludeFilter();
        Set<String> excludes = mSuite.getExcludeFilter();

        assertTrue(includes.contains("CtsCameraTestCases"));
        assertTrue(excludes.contains("CtsSecurityTestCases"));
        // By default, subplan sets inLocalRetry = true to avoid dumping 40-50GB configs locally
        assertTrue(mSuite.isInLocalRetry());
    }

    @Test
    public void testSubPlan_disabledInLocalRetryForCi() throws Exception {
        File subPlanFile = new File(mSubPlansDir, "test-subplan.xml");
        String xml =
                String.join(
                        "\n",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                        "<SubPlan version=\"2.0\">",
                        "  <Entry include=\"CtsCameraTestCases\" />",
                        "</SubPlan>");
        FileUtil.writeToFile(xml, subPlanFile);

        OptionSetter setter = new OptionSetter(mSuite);
        setter.setOptionValue(BaseTestSuite.SUBPLAN_OPTION, "test-subplan");
        setter.setOptionValue(CompatibilityTestSuite.SUBPLAN_IN_LOCAL_RETRY_OPTION, "false");

        mSuite.setupFilters(mTestsDir);

        assertTrue(mSuite.getIncludeFilter().contains("CtsCameraTestCases"));
        // When disabled for CI, inLocalRetry remains false
        assertFalse(mSuite.isInLocalRetry());
    }

    @Test
    public void testSubPlan_multiFileChaining() throws Exception {
        File subPlan1 = new File(mRootDir, "subplan1.xml");
        String xml1 =
                String.join(
                        "\n",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                        "<SubPlan version=\"2.0\">",
                        "  <Entry include=\"CtsCameraTestCases\" />",
                        "</SubPlan>");
        FileUtil.writeToFile(xml1, subPlan1);

        File subPlan2 = new File(mRootDir, "subplan2.xml");
        String xml2 =
                String.join(
                        "\n",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                        "<SubPlan version=\"2.0\">",
                        "  <Entry exclude=\"CtsSecurityTestCases\" />",
                        "</SubPlan>");
        FileUtil.writeToFile(xml2, subPlan2);

        OptionSetter setter = new OptionSetter(mSuite);
        setter.setOptionValue(BaseTestSuite.SUBPLAN_OPTION, subPlan1.getAbsolutePath());
        setter.setOptionValue(BaseTestSuite.SUBPLAN_OPTION, subPlan2.getAbsolutePath());
        setter.setOptionValue(CompatibilityTestSuite.SUBPLAN_IN_LOCAL_RETRY_OPTION, "false");

        mSuite.setupFilters(mTestsDir);

        Set<String> includes = mSuite.getIncludeFilter();
        Set<String> excludes = mSuite.getExcludeFilter();

        assertEquals(1, includes.size());
        assertTrue(includes.contains("CtsCameraTestCases"));

        assertEquals(1, excludes.size());
        assertTrue(excludes.contains("CtsSecurityTestCases"));
        assertFalse(mSuite.isInLocalRetry());
    }
}
