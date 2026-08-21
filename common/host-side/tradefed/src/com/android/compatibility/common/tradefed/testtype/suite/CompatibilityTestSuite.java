/*
 * Copyright (C) 2017 The Android Open Source Project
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

import com.android.compatibility.common.tradefed.build.CompatibilityBuildHelper;
import com.android.compatibility.common.tradefed.testtype.retry.RetryFactoryTest;
import com.android.ddmlib.Log.LogLevel;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.config.IConfiguration;
import com.android.tradefed.config.Option;
import com.android.tradefed.config.OptionClass;
import com.android.tradefed.log.LogUtil.CLog;
import com.android.tradefed.testtype.IAbi;
import com.android.tradefed.testtype.suite.BaseTestSuite;
import com.android.tradefed.testtype.suite.SuiteModuleLoader;
import com.android.tradefed.testtype.suite.SuiteTestFilter;
import com.android.tradefed.testtype.suite.TestSuiteInfo;

import com.google.common.annotations.VisibleForTesting;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A Test for running Compatibility Test Suite with new suite system. */
@OptionClass(alias = "compatibility")
public final class CompatibilityTestSuite extends BaseTestSuite {

    public static final String SUBPLAN_IN_LOCAL_RETRY_OPTION = "subplan-in-local-retry";

    // TODO: remove this option when CompatibilityTest goes away
    @Option(
            name = RetryFactoryTest.RETRY_OPTION,
            shortName = 'r',
            description = "Copy of --retry from CompatibilityTest to prevent using it.")
    private Integer mRetrySessionId = null;

    @Option(
            name = SUBPLAN_IN_LOCAL_RETRY_OPTION,
            description =
                    "Whether to treat subplan runs as in-local-retry mode to skip dumping"
                            + " module configuration files (saving disk space in local xTS runs).")
    private boolean mSubPlanInLocalRetry = true;

    private CompatibilityBuildHelper mBuildHelper;

    /**
     * Ctor that sets some default for Compatibility runs.
     */
    public CompatibilityTestSuite() {
        setSkipjarLoading(true);
    }

    @Override
    public void setBuild(IBuildInfo buildInfo) {
        super.setBuild(buildInfo);
        mBuildHelper = new CompatibilityBuildHelper(buildInfo);
    }

    @Override
    public File getTestsDir() throws FileNotFoundException {
        return mBuildHelper.getTestsDir();
    }

    @Override
    public SuiteModuleLoader createModuleLoader(
            Map<String, LinkedHashSet<SuiteTestFilter>> includeFiltersFormatted,
            Map<String, LinkedHashSet<SuiteTestFilter>> excludeFiltersFormatted,
            List<String> testArgs,
            List<String> moduleArgs) {
        return new CompatibilitySuiteModuleLoader(includeFiltersFormatted,
                excludeFiltersFormatted, testArgs, moduleArgs);
    }

    @Override
    public LinkedHashMap<String, IConfiguration> loadTests() {
        if (mRetrySessionId != null) {
            throw new IllegalArgumentException(
                    String.format("--retry cannot be specified with %s[*].xml. "
                            + "Use 'run retry --retry <session id>' instead.",
                            TestSuiteInfo.getInstance().getName().toLowerCase()));
        }
        return super.loadTests();
    }

    /** Sets the include/exclude filters up based on subplans or module names. */
    @Override
    @VisibleForTesting
    protected void setupFilters(File testDir) throws FileNotFoundException {
        super.setupFilters(testDir);
        if (mSubPlanInLocalRetry && !getSubPlans().isEmpty()) {
            setInLocalRetry(true);
        }
    }

    /**
     * Allow to reset the requested session id for retry.
     */
    public final void resetRetryId() {
        mRetrySessionId = null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public LinkedHashMap<String, IConfiguration> loadingStrategy(
            Set<IAbi> abis, List<File> testsDirs, String suitePrefix, String suiteTag) {
        LinkedHashMap<String, IConfiguration> loadedConfigs =
                super.loadingStrategy(abis, testsDirs, suitePrefix, suiteTag);
        // Add an extra check in CTS since we never expect the config folder to be empty.
        if (loadedConfigs.size() == 0) {
            // Only log if nothing to run.
            CLog.logAndDisplay(LogLevel.DEBUG,
                    "No module that needed to run were found. nothing to do.");
        }
        return loadedConfigs;
    }
}
