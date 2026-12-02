/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.naming_strategy;

import com.powsybl.commons.report.ReportNode;
import com.powsybl.iidm.network.BoundaryLine;
import com.powsybl.iidm.network.Branch;
import com.powsybl.iidm.network.Bus;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.Switch;
import com.powsybl.ucte.converter.NamingStrategy;
import com.powsybl.ucte.converter.UcteException;
import com.powsybl.ucte.network.UcteElementId;
import com.powsybl.ucte.network.UcteNodeCode;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static com.powsybl.ucte.network.UcteElementId.parseUcteElementId;
import static com.powsybl.ucte.network.UcteNodeCode.parseUcteNodeCode;

public abstract class AbstractCeNamingStrategy implements NamingStrategy {
    protected final Map<String, UcteNodeCode> ucteNodeIds = new HashMap<>();
    protected final Map<String, UcteElementId> ucteElementIds = new HashMap<>();

    protected abstract UcteNodeCode renameNode(final UcteNodeCode ucteNodeCode);

    @Override
    public void initializeNetwork(Network network, ReportNode reportNode) {
        //Empty implementation by default
    }

    @Override
    public UcteElementId getUcteElementId(final Switch sw) {
        return getUcteElementId(sw.getId());
    }

    @Override
    public UcteElementId getUcteElementId(final Branch branch) {
        return getUcteElementId(branch.getId());
    }

    @Override
    public UcteElementId getUcteElementId(final BoundaryLine boundaryLine) {
        return getUcteElementId(boundaryLine.getId());
    }

    @Override
    public UcteNodeCode getUcteNodeCode(final Bus bus) {
        return getUcteNodeCode(bus.getId());
    }

    @Override
    public UcteNodeCode getUcteNodeCode(final BoundaryLine boundaryLine) {
        return getUcteNodeCode(boundaryLine.getPairingKey());
    }

    @Override
    public UcteNodeCode getUcteNodeCode(final String id) {
        return ucteNodeIds.computeIfAbsent(id, k -> parseUcteNodeCode(k)
                .map(this::renameNode)
                .orElseThrow(() -> new UcteException("Invalid UCTE node identifier: " + k)));
    }

    @Override
    public UcteElementId getUcteElementId(final String id) {
        return ucteElementIds.computeIfAbsent(id, k -> parseUcteElementId(k)
                .map(this::renameBranch)
                .orElseThrow(() -> new UcteException("Invalid UCTE element identifier: " + k)));
    }

    public void initializeNetwork(final Network network) {
        initializeNetwork(network, ReportNode.NO_OP);
    }

    protected UcteElementId renameBranch(final UcteElementId ucteElementId) {
        renameNode(ucteElementId.getNodeCode1());
        renameNode(ucteElementId.getNodeCode2());
        return ucteElementId;
    }

    protected static boolean nodeNameMatches(final UcteNodeCode nodeCode, final String regex) {
        return Pattern.compile(regex).matcher(nodeCode.toString()).matches();
    }
}
