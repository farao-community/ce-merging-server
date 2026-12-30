/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.naming_strategy.dk_renaming;

import com.farao_community.farao.ce_merging.merging.process.naming_strategy.AbstractCeNamingStrategy;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.iidm.network.Network;
import com.powsybl.ucte.network.UcteNodeCode;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.COMMA;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.DK_HVDC_XNODES_PROPERTY;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.DK_NAMING_STRATEGY;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.ONE;
import static com.powsybl.ucte.network.UcteCountryCode.DE;
import static com.powsybl.ucte.network.UcteCountryCode.DK;
import static com.powsybl.ucte.network.UcteCountryCode.XX;

public class DKNamingStrategy extends AbstractCeNamingStrategy {

    private List<String> dkHvdcXnodes = Collections.emptyList();

    @Override
    public void initializeNetwork(final Network network, final ReportNode reportNode) {
        dkHvdcXnodes = Collections.emptyList();
        String raw = network.getProperty(DK_HVDC_XNODES_PROPERTY);
        if (StringUtils.isNotBlank(raw)) {
            dkHvdcXnodes = Arrays.asList(raw.split(COMMA));
        }
    }

    @Override
    public String getName() {
        return DK_NAMING_STRATEGY;
    }

    protected UcteNodeCode renameNode(final UcteNodeCode ucteNodeCode) {
        if (ucteNodeCode.getUcteCountryCode() == DE) {
            final String spot = ucteNodeCode.getGeographicalSpot();
            if (spot.startsWith(ONE)) {
                ucteNodeCode.setUcteCountryCode(DK);
            } else if (dkHvdcXnodes.contains(spot)) {
                ucteNodeCode.setUcteCountryCode(XX);
            }
        }

        return ucteNodeCode;
    }

}
