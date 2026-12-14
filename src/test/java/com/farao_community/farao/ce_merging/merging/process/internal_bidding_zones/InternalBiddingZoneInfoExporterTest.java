/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones;

import com.farao_community.farao.ce_merging.common.util.JaxbUtils;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.BiddingZoneUCTEDocument;
import com.powsybl.iidm.network.Network;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Properties;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.UCTE_FORMAT;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.InternalBiddingZoneInfoExporter.ORDER_ITALIAN_NODES_BY_BIDDING_ZONE;
import static com.powsybl.ucte.converter.UcteExporter.POST_PROCESSORS;
import static org.assertj.core.api.Assertions.assertThat;
import static test_utils.CeTestUtils.stringPathOf;

class InternalBiddingZoneInfoExporterTest {
    @TempDir
    Path tempDir;

    private static final String EXPECTED_NODE_COUNT_HEADER = "Bidding zones grouped in nodes of IT: FICTIVE_Z1=2, FICTIVE_Z2=1, UNMAPPED=1";
    private static final String EXPECTED_CONTENT = """
            FICTIVE_Z1 2 Nodes First Node: IA____11, Last Node: IB____11
            FICTIVE_Z2 1 Nodes First Node: IA____12, Last Node: IA____12
            UNMAPPED 1 Nodes First Node: IA____21, Last Node: IA____21
            ##N
            ##ZFR
            FA____11 France A1    0 2 400.00 10.0000 0.00000 -100.00 0.00000 0.00000 -200.00 100.000 -100.00                               G
            FA____12 France A2    0 0        10.0000 0.00000 0.00000 0.00000
            FA____21 France A3    0 0        10.0000 0.00000 0.00000 0.00000
            FB____11 France B1    0 0        10.0000 0.00000 0.00000 0.00000
            ##ZIT
            IA____11 Italia A1    0 2 400.00 10.0000 0.00000 -100.00 0.00000 0.00000 -200.00 100.000 -100.00                               G
            IB____11 Italia B1    0 0        10.0000 0.00000 0.00000 0.00000
            IA____12 Italia A2    0 0        10.0000 0.00000 0.00000 0.00000
            IA____21 Italia A3    0 0        10.0000 0.00000 0.00000 0.00000
            ##L
            IA____11 IB____11 1 0 0.5500 1.6800 13.25000   5000 Line A1-B1
            IA____12 IB____11 1 8 0.5500 1.6800 13.25000   5000 Line A2-B1
            ##T
            IA____11 IA____21 1 0 400.0 225.0 5000. 0.5500 1.6800 13.25000 0.0000   5000 Transfo A
            ##R
            IA____11 IA____21 1 2.000  7  -3
            """;

    @Test
    void shouldExportNetworkWithInternalBiddingZoneInfo() throws IOException {

        final Network network = Network.read(stringPathOf("internal_bidding_zones/ita_fictive.uct"));

        InternalBiddingZoneInfoExporter.feedBiddingZonesInfo(network,
                                                             JaxbUtils.readFromPath(BiddingZoneUCTEDocument.class,
                                                                                    stringPathOf("internal_bidding_zones/20261003_0030_IT_BZ_UCTE.xml")),
                                                             OffsetDateTime.parse("2026-10-03T00:30+02:00"));

        final Path exportedCgmPath = tempDir.resolve("ita_fictive_with_bidding_zones.uct");
        final Properties parameters = new Properties();
        parameters.put(POST_PROCESSORS, ORDER_ITALIAN_NODES_BY_BIDDING_ZONE);
        network.write(UCTE_FORMAT, parameters, exportedCgmPath);

        final String exportResult = Files.readString(exportedCgmPath);
        assertThat(exportResult).contains(EXPECTED_NODE_COUNT_HEADER, EXPECTED_CONTENT);
    }
}
