/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones;

import com.farao_community.farao.ce_merging.merging.task.entities.Configurations;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.farao_community.farao.ce_merging.merging.task.entities.VirtualHubRecord;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.BiddingZoneUCTEDocument;
import com.powsybl.iidm.network.Network;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Properties;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.UCTE_FORMAT;
import static com.farao_community.farao.ce_merging.common.util.JaxbUtils.readFromPath;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.InternalBiddingZoneInfoExporter.ORDER_ITALIAN_NODES_BY_BIDDING_ZONE;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.InternalBiddingZoneInfoExporter.feedBiddingZonesInfo;
import static com.powsybl.ucte.converter.UcteExporter.POST_PROCESSORS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static test_utils.CeTestUtils.stringPathOf;

class InternalBiddingZoneInfoExporterTest {
    @TempDir
    Path tempDir;

    private static final String EXPECTED_COMMENT = """
            Bidding zones grouped in nodes of IT: FICTIVE_Z1=2, FICTIVE_Z2=1, INOR=1, UNMAPPED=1
            FICTIVE_Z1 2 Nodes First Node: IA____11, Last Node: IB____11
            FICTIVE_Z2 1 Nodes First Node: IA____12, Last Node: IA____12
            INOR 1 Nodes First Node: IA____31, Last Node: IA____31
            UNMAPPED 1 Nodes First Node: IA____21, Last Node: IA____21""";

    private static final String EXPECTED_ZIT_BLOCK = """
            ##ZIT
            IA____11 Italia A1    0 2 400.00 10.0000 0.00000 -100.00 0.00000 0.00000 -200.00 100.000 -100.00                               G
            IB____11 Italia B1    0 0        10.0000 0.00000 0.00000 0.00000
            IA____12 Italia A2    0 0        10.0000 0.00000 0.00000 0.00000
            IA____31 Italia A4    0 0        10.0000 0.00000 0.00000 0.00000
            IA____21 Italia A3    0 0        10.0000 0.00000 0.00000 0.00000
            """;

    @Test
    void shouldExportNetworkWithInternalBiddingZoneInfo() throws IOException {

        final Network network = Network.read(stringPathOf("internal_bidding_zones/ita_fictive.uct"));
        final MergingTask task = mock(MergingTask.class);
        when(task.getTargetDate()).thenReturn(OffsetDateTime.parse("2026-10-03T00:30+02:00"));
        final Configurations configurations = new Configurations();
        configurations.setVirtualHubList(List.of(new VirtualHubRecord("CODE", "EIC", "IA____31", "INOR", "EIC")));
        when(task.getConfigurations()).thenReturn(configurations);

        feedBiddingZonesInfo(network,
                             readFromPath(BiddingZoneUCTEDocument.class, stringPathOf("internal_bidding_zones/20261003_0030_IT_BZ_UCTE.xml")),
                             task);

        final Path exportedCgmPath = tempDir.resolve("ita_fictive_with_bidding_zones.uct");
        final Properties parameters = new Properties();
        parameters.put(POST_PROCESSORS, ORDER_ITALIAN_NODES_BY_BIDDING_ZONE);
        network.write(UCTE_FORMAT, parameters, exportedCgmPath);

        final String exportResult = Files.readString(exportedCgmPath);
        assertThat(exportResult).contains(EXPECTED_COMMENT, EXPECTED_ZIT_BLOCK);
    }
}
