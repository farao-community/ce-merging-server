/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.naming_strategy.pisa;

import com.farao_community.farao.ce_merging.merging.process.naming_strategy.AbstractCeNamingStrategy;
import com.powsybl.iidm.network.Network;
import com.powsybl.ucte.network.UcteNodeCode;

import java.util.regex.Pattern;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.PISA_NAMING_STRATEGY;
import static com.powsybl.ucte.network.UcteCountryCode.IT;
import static com.powsybl.ucte.network.UcteCountryCode.XX;

public class PisaNamingStrategy extends AbstractCeNamingStrategy {

    public static final Pattern FFG_NODE_NAME_PATTERN = Pattern.compile("FFG\\.IL1[1-4]");
    public static final Pattern XPI_NODE_NAME_PATTERN = Pattern.compile("XPI_GI1[1-2]");

    @Override
    public void initializeNetwork(Network network) {
        //Empty implementation by default
    }

    @Override
    public String getName() {
        return PISA_NAMING_STRATEGY;
    }

    @Override
    protected UcteNodeCode renameNode(final UcteNodeCode ucteNodeCode) {
        if (FFG_NODE_NAME_PATTERN.matcher(ucteNodeCode.toString()).matches()) {
            ucteNodeCode.setUcteCountryCode(XX);
        }
        if (XPI_NODE_NAME_PATTERN.matcher(ucteNodeCode.toString()).matches()) {
            ucteNodeCode.setUcteCountryCode(IT);
        }
        return ucteNodeCode;
    }

}
