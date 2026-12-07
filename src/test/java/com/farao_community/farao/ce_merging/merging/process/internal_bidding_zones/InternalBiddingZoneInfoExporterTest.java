/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones;

import com.farao_community.farao.ce_merging.common.CeMergingConstants;
import com.farao_community.farao.ce_merging.common.util.JaxbUtils;
import com.farao_community.farao.ce_merging.merging.task.entities.Inputs;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.farao_community.farao.ce_merging.merging.task.entities.Outputs;
import com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.BiddingZoneUCTEDocument;
import com.powsybl.iidm.network.Network;
import com.powsybl.ucte.converter.UcteExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import test_utils.TaskTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static test_utils.CeTestUtils.stringPathOf;
import static test_utils.CeTestUtils.withArtifact;

class InternalBiddingZoneInfoExporterTest {
    @TempDir
    Path tempDir;

    private static final Logger LOGGER = LoggerFactory.getLogger(InternalBiddingZoneInfoExporterTest.class);

    @Test
    void shouldExportNetworkWithInternalBiddingZoneInfo() throws IOException {
        final MergingTask task = createTask();

        InternalBiddingZoneInfoExporter.feedBiddingZonesInfo(task.getArtifact(ArtifactType.CGM_FILE_AFTER_PST, Network.class),
                                                             JaxbUtils.readFromPath(BiddingZoneUCTEDocument.class,
                                                                                    stringPathOf("internal_bidding_zones/20261003_0030_IT_BZ_UCTE.xml")),
                                                             task.getTargetDate());

        final Path exportedCgmPath = tempDir.resolve("ita_fictive_with_bidding_zones.uct");
        task.getOutputs().getCgm().setPath(exportedCgmPath.toString());
        final Properties parameters = new Properties();
        parameters.put(UcteExporter.POST_PROCESSORS, InternalBiddingZoneInfoExporter.NAME);
        task.getArtifact(ArtifactType.CGM_FILE_AFTER_PST, Network.class)
                .write(CeMergingConstants.UCTE_FORMAT, parameters, Path.of(task.getOutputs().getCgm().getPath()));

        final String exportResult = Files.readString(exportedCgmPath);
        LOGGER.info(exportResult);
        assertTrue(exportResult.contains("UNMAPPED=1"));
    }

    private MergingTask createTask() {
        final Inputs inputs = new Inputs();
        inputs.setTargetDate(OffsetDateTime.parse("2026-10-03T00:30+02:00"));

        final Outputs outputs = new Outputs();

        final MergingTask task = new MergingTask();
        task.setInputs(inputs);
        task.setArtifacts(withArtifact(ArtifactType.CGM_FILE_AFTER_PST, "ita_fictive.uct", stringPathOf("internal_bidding_zones") + "/"));
        task.setOutputs(outputs);
        TaskTestUtils.setTaskDefaultConfigurations(task);
        return task;
    }
}
