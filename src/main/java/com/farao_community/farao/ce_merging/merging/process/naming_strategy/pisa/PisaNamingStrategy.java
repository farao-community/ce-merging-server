/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.naming_strategy.pisa;

import com.farao_community.farao.ce_merging.merging.process.naming_strategy.AbstractCeNamingStrategy;
import com.powsybl.ucte.network.UcteNodeCode;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.PISA_NAMING_STRATEGY;
import static com.powsybl.ucte.network.UcteCountryCode.IT;
import static com.powsybl.ucte.network.UcteCountryCode.XX;

public class PisaNamingStrategy extends AbstractCeNamingStrategy {
    public static final String FORMER_FR_NODE_REGEX = "FFG\\.IL1[1-4]";
    public static final String FUTURE_ITA_NODE_REGEX = "XPI_GI1[1-2]";

    @Override
    public String getName() {
        return PISA_NAMING_STRATEGY;
    }

    @Override
    protected UcteNodeCode renameNode(final UcteNodeCode ucteNodeCode) {
        if (nodeNameMatches(ucteNodeCode, FORMER_FR_NODE_REGEX)) {
            ucteNodeCode.setUcteCountryCode(XX);
        }
        if (nodeNameMatches(ucteNodeCode, FUTURE_ITA_NODE_REGEX)) {
            ucteNodeCode.setUcteCountryCode(IT);
        }
        return ucteNodeCode;
    }

}
