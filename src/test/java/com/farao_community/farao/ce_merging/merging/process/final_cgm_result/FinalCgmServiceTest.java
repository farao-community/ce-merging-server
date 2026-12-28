/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.final_cgm_result;

import com.farao_community.farao.ce_merging.common.config.CeMergingConfiguration;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositionsValues;
import com.farao_community.farao.ce_merging.common.util.LoadFlowUtils;
import com.farao_community.farao.ce_merging.common.util.NetworkUtil;
import com.farao_community.farao.ce_merging.merging.process.xnode.XnodesCalculation;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.farao_community.farao.ce_merging.merging.task.entities.SavedFile;
import com.powsybl.iidm.network.BoundaryLine;
import com.powsybl.iidm.network.Network;
import com.powsybl.loadflow.LoadFlow;
import com.powsybl.loadflow.LoadFlowParameters;
import com.powsybl.loadflow.LoadFlowResult;
import com.powsybl.loadflow.LoadFlowRunParameters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import test_utils.TaskTestUtils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;

import static com.farao_community.farao.ce_merging.common.util.NetworkUtil.isBoundaryLineBorderOf;
import static com.farao_community.farao.ce_merging.common.util.NetworkUtil.isTiedToBorderOf;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.CGM_NET_POSITIONS_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.TaskStatus.CREATED;
import static com.powsybl.iidm.network.ComponentConstants.MAIN_NUM;
import static com.powsybl.iidm.network.Country.IT;
import static com.powsybl.iidm.network.Country.ME;
import static com.powsybl.loadflow.LoadFlowResult.ComponentResult.Status.CONVERGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static test_utils.CeTestUtils.getTestConfiguration;
import static test_utils.CeTestUtils.stringPathOf;
import static test_utils.CeTestUtils.taskWithIdAndStatus;

class FinalCgmServiceTest {

    private LoadFlow.Runner loadFlowRunner;
    private FinalCgmService service;
    private MergingTask task;

    @BeforeEach
    void setUp() throws IOException {
        loadFlowRunner = mock(LoadFlow.Runner.class);
        final LoadFlowResult loadFlowResult = mock(LoadFlowResult.class);
        final LoadFlowResult.ComponentResult componentResult = mock(LoadFlowResult.ComponentResult.class);
        when(componentResult.getSynchronousComponentNum()).thenReturn(MAIN_NUM);
        when(componentResult.getStatus()).thenReturn(CONVERGED);
        when(componentResult.getSlackBusResults()).thenReturn(Collections.emptyList());
        when(loadFlowResult.getComponentResults()).thenReturn(Collections.singletonList(componentResult));
        when(loadFlowResult.isOk()).thenReturn(true);
        when(loadFlowRunner.run(any(Network.class), any(LoadFlowRunParameters.class))).thenReturn(loadFlowResult);
        final XnodesCalculation xnodesCalculation = mock(XnodesCalculation.class);

        task = taskWithIdAndStatus(1L, CREATED);
        task.getOutputs().setCgm(new SavedFile("cgm", stringPathOf("finalCgm/network_ok.uct"), "cgm"));
        task.getConfigurations().setLoadFlowParameters(new LoadFlowParameters());
        TaskTestUtils.setTaskDefaultConfigurations(task);

        final CeMergingConfiguration configuration = getTestConfiguration();
        Files.createDirectories(Paths.get(configuration.getArtifactsDirectoryPath(task)));
        Files.createDirectories(Paths.get(configuration.getOutputsDirectoryPath(task)));
        service = new FinalCgmService(configuration, () -> loadFlowRunner, xnodesCalculation);
    }

    @Test
    void shouldHandleVirtualHubsInNetPosition() throws FileNotFoundException {
        try (MockedStatic<LoadFlowUtils> loadFlowUtils = mockStatic(LoadFlowUtils.class, CALLS_REAL_METHODS);
             MockedStatic<NetworkUtil> networkUtil = mockStatic(NetworkUtil.class, CALLS_REAL_METHODS)) {
            loadFlowUtils.when(() -> LoadFlowUtils.getBorderFlow(argThat((BoundaryLine boundaryLine) -> isBoundaryLineBorderOf(IT).test(boundaryLine)), any(LoadFlowParameters.ComponentMode.class)))
                    .thenReturn(1.0);
            networkUtil.when(() -> NetworkUtil.getLeavingFlow(argThat((BoundaryLine boundaryLine) -> isBoundaryLineBorderOf(IT)
                            .and(isTiedToBorderOf(ME)).test(boundaryLine))))
                    .thenReturn(1.0);
            service.computeFinalCgmResult(task);
        }
        final FinalCgmResult result = task.getArtifact(CGM_NET_POSITIONS_FILE, FinalCgmResult.class);
        final NetPositionsValues itaNp = result.getNetPositionsResults().get(IT).getGlobalNetPosition();
        assertThat(itaNp.getWithVirtualHubs()).isEqualTo(2);
        assertThat(itaNp.getWithoutVirtualHubs()).isEqualTo(0);
    }
}
