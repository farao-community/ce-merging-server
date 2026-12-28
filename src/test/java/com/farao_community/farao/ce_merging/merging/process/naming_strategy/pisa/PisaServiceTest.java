/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.naming_strategy.pisa;

import com.farao_community.farao.ce_merging.common.config.CeMergingConfiguration;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositions;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositionsResults;
import com.farao_community.farao.ce_merging.merging.task.entities.Inputs;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.powsybl.iidm.network.Network;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import test_utils.assertions.NetworkAssert;

import java.io.File;
import java.io.FileNotFoundException;

import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.CGM_FILE_AFTER_PISA_RENAMING;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.IGMS_NET_POSITIONS_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.TOPOLOGICAL_MERGE_FILE;
import static com.powsybl.iidm.network.Country.IT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static test_utils.CeTestUtils.createMockTask;
import static test_utils.CeTestUtils.mockSavedFile;
import static test_utils.CeTestUtils.stringPathOf;
import static test_utils.CeTestUtils.withArtifact;
import static test_utils.assertions.CeThrowableAssert.assertThatThrownBy;

class PisaServiceTest {

    private final CeMergingConfiguration configuration = mock(CeMergingConfiguration.class);
    private static final String PISA_RESOURCES_PATH = stringPathOf("pisa") + "/";

    @TempDir
    private File tempDirectory;

    @Test
    void shouldDisplaceNodes() throws FileNotFoundException {
        final MergingTask task = getPisaTask("network_ok.uct");
        when(configuration.getArtifactsDirectoryPath(any(MergingTask.class))).thenReturn(tempDirectory.getPath());
        final PisaService service = new PisaService(configuration);
        service.displacePisaNodes(task);

        assertThat(task.getArtifacts().getFile(CGM_FILE_AFTER_PISA_RENAMING)).isNotNull();
        final Network cgm = task.getArtifact(CGM_FILE_AFTER_PISA_RENAMING, Network.class);

        NetworkAssert.assertThat(cgm)
                .hasBoundaryLine("XFG.IL11 F.TEST11 1")
                .hasLine("IPI_GI11 I.TEST11 1")
                .hasBoundaryLine("IPI_GI11 XFG.IL11 1")
                .hasBoundaryLine("XFG.IL13 IPI_GI12 1")
                .hasLine("I.TEST11 IPI_GI12 1");

        final NetPositions italianNp = task.getArtifact(IGMS_NET_POSITIONS_FILE, NetPositionsResults.class).get(IT);

        assertThat(italianNp.getVirtualHubsExchanges())
                .containsEntry("XFG.IL11", 500.0)
                .containsEntry("XFG.IL13", 500.0);
    }

    @Test
    void shouldThrowExceptionIfInvalidLineConnected() {
        final MergingTask task = getPisaTask("network_ko.uct");
        final PisaService service = new PisaService(configuration);
        assertThatThrownBy(() -> service.displacePisaNodes(task))
                .isValidServiceException()
                .hasMessage("PiSa post-treatment: cannot remove line FFG.IL11 FFG.IL12 1 because it is in operation.");
    }

    private MergingTask getPisaTask(final String networkName) {
        final MergingTask task = createMockTask(1L, new Inputs(), withArtifact(TOPOLOGICAL_MERGE_FILE, networkName, PISA_RESOURCES_PATH));
        task.getArtifacts().putFile(IGMS_NET_POSITIONS_FILE, mockSavedFile("igmsNetPositions.json", PISA_RESOURCES_PATH));
        return task;
    }
}
