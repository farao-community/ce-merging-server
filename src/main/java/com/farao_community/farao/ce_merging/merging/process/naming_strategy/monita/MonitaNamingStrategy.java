/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.naming_strategy.monita;

import com.farao_community.farao.ce_merging.merging.process.naming_strategy.AbstractCeNamingStrategy;
import com.powsybl.ucte.network.UcteNodeCode;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.MONITA_NAMING_STRATEGY;
import static com.powsybl.ucte.network.UcteCountryCode.XX;

public class MonitaNamingStrategy extends AbstractCeNamingStrategy {
    private static final String MONITA_NODE_NAME_REGEX = "I(KOT|CEP)R[12]2[0-9A-Z]";

    @Override
    public String getName() {
        return MONITA_NAMING_STRATEGY;
    }

    @Override
    protected UcteNodeCode renameNode(final UcteNodeCode ucteNodeCode) {
        if (ucteNodeCode.toString().matches(MONITA_NODE_NAME_REGEX)) {
            ucteNodeCode.setUcteCountryCode(XX);
            ucteNodeCode.setBusbar('0');
        }
        return ucteNodeCode;
    }

}
