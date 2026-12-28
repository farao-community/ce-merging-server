/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.naming_strategy.pisa;

import com.powsybl.iidm.network.BoundaryLine;
import com.powsybl.iidm.network.BoundaryLineAdder;
import com.powsybl.iidm.network.Bus;
import com.powsybl.iidm.network.CurrentLimitsAdder;
import com.powsybl.iidm.network.Generator;
import com.powsybl.iidm.network.Line;
import com.powsybl.iidm.network.LoadingLimits;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.Substation;
import com.powsybl.iidm.network.Terminal;
import com.powsybl.iidm.network.TieLine;
import com.powsybl.iidm.network.VoltageLevel;
import com.powsybl.iidm.network.regulation.RegulationMode;
import com.powsybl.ucte.network.UcteCountryCode;

import java.util.List;
import java.util.Optional;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.BUS_ID_LENGTH;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.ELEMENT_NAME_PROPERTY;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.LINE_ID_FORMAT;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.MAX_FICTITIOUS_P;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.SUBSTATION_ID_LENGTH;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.VOLTAGE_LEVEL_ID_LENGTH;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.XNODES_PREFIX;
import static com.farao_community.farao.ce_merging.common.util.NetworkUtil.getBusGenerator;
import static com.farao_community.farao.ce_merging.common.util.NetworkUtil.getNodeName;
import static com.farao_community.farao.ce_merging.common.util.NetworkUtil.toCountryElementId;
import static com.farao_community.farao.ce_merging.merging.process.naming_strategy.pisa.PisaService.willBecomeFrenchXnode;
import static com.powsybl.iidm.network.Country.IT;
import static com.powsybl.iidm.network.TopologyKind.BUS_BREAKER;
import static com.powsybl.ucte.network.UcteCountryCode.XX;

public final class PisaXnodesReplacer {
    private final Network network;

    private PisaXnodesReplacer(final Network network) {
        this.network = network;
    }

    public static PisaXnodesReplacer on(final Network network) {
        return new PisaXnodesReplacer(network);
    }

    void replace(final List<BoundaryLine> boundaryLines) {

        boundaryLines.stream()
                .map(BoundaryLine::getTieLine)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .forEach(TieLine::remove);

        boundaryLines.forEach(this::createCorrespondingLine);
    }

    private void createCorrespondingLine(final BoundaryLine boundaryLine) {

        final String substationId = toItalianElementId(boundaryLine, SUBSTATION_ID_LENGTH);
        final Substation substation = network.getSubstation(substationId);
        final VoltageLevel voltageLevel = network.getVoltageLevel(toItalianElementId(boundaryLine, VOLTAGE_LEVEL_ID_LENGTH));
        final String busId = toItalianElementId(boundaryLine, BUS_ID_LENGTH);
        final Bus bus = network.getBusBreakerView().getBus(busId);
        final Substation xNodeSubstation = substation != null ? substation : createDefaultSubstation(substationId);
        final VoltageLevel xNodeVoltageLevel = voltageLevel != null ? voltageLevel : createDefaultVoltageLevel(boundaryLine, xNodeSubstation);

        final Bus xNodeBus = bus != null ? bus : xNodeVoltageLevel.getBusBreakerView().newBus()
                .setId(busId)
                .add();

        if (willBecomeFrenchXnode(boundaryLine.getTerminal())) {
            addInverseBoundaryLine(boundaryLine, xNodeVoltageLevel, xNodeBus);
        } else {
            createLineFromBoundaryLine(boundaryLine, xNodeBus, xNodeVoltageLevel);
        }

        boundaryLine.remove();
    }

    private void addInverseBoundaryLine(final BoundaryLine boundaryLine,
                                        final VoltageLevel voltageLevel,
                                        final Bus xNodeBus) {
        final Terminal terminal = boundaryLine.getTerminal();
        final String frenchBusId = XNODES_PREFIX + getBusId(terminal).substring(1);
        final String italianNodeId = UcteCountryCode.IT.getUcteCode() + xNodeBus.getId().substring(1);

        final boolean wentFromXnode = boundaryLine.getId().startsWith(XNODES_PREFIX);

        final Generator generator = getBusGenerator(frenchBusId, network);
        final BoundaryLineAdder adder = voltageLevel.newBoundaryLine()
                .setB(boundaryLine.getB())
                .setG(boundaryLine.getG())
                .setR(boundaryLine.getR())
                .setX(boundaryLine.getX())
                .setPairingKey(toCountryElementId(XX, getNodeName(terminal), BUS_ID_LENGTH))
                .setEnsureIdUnicity(true)
                .setFictitious(boundaryLine.isFictitious())
                .setId(getLineName(italianNodeId, frenchBusId, wentFromXnode))
                .setBus(terminal.isConnected() ? italianNodeId : null)
                .setP0(boundaryLine.getP0())
                .setQ0(boundaryLine.getQ0())
                .setConnectableBus(italianNodeId);

        Optional.ofNullable(generator)
                .ifPresentOrElse(generation -> adder.newGeneration()
                                         .setMinP(generation.getMinP())
                                         .setMaxP(generation.getMaxP())
                                         .setTargetP(generation.getTargetP())
                                         .setTargetQ(generation.getLocalTargetQ())
                                         .setTargetV(generation.getLocalTargetV())
                                         .setVoltageRegulationOn(generation.isRegulatingWithMode(RegulationMode.VOLTAGE))
                                         .add(),
                                 () -> adder.newGeneration() // will be useless in future release : https://github.com/powsybl/powsybl-core/pull/4105
                                         .setMinP(-MAX_FICTITIOUS_P)
                                         .setMaxP(MAX_FICTITIOUS_P)
                                         .setTargetP(0)
                                         .setTargetQ(0)
                                         .setTargetV(voltageLevel.getNominalV())
                                         .setVoltageRegulationOn(false)
                                         .add());

        adder.add();

    }

    private void createLineFromBoundaryLine(final BoundaryLine boundaryLine,
                                            final Bus xNodeBus,
                                            final VoltageLevel xNodeVoltageLevel) {
        final Terminal terminal = boundaryLine.getTerminal();
        final String xNodeId = xNodeBus.getId();
        final boolean fromXNode = boundaryLine.getId().startsWith(XNODES_PREFIX);
        final double g = boundaryLine.getG();
        final double b = boundaryLine.getB();

        final Line line = network.newLine()
                .setEnsureIdUnicity(true)
                .setId(getLineName(xNodeId, getBusId(terminal), fromXNode))
                .setVoltageLevel1(fromXNode ? xNodeVoltageLevel.getId() : terminal.getVoltageLevel().getId())
                .setVoltageLevel2(fromXNode ? terminal.getVoltageLevel().getId() : xNodeVoltageLevel.getId())
                .setBus1(fromXNode ? xNodeId : getConnectedBusIdOrElse(terminal, null))
                .setBus2(fromXNode ? getConnectedBusIdOrElse(terminal, null) : xNodeId)
                .setConnectableBus1(fromXNode ? xNodeId : getConnectableBusId(terminal))
                .setConnectableBus2(fromXNode ? getConnectableBusId(terminal) : xNodeId)
                .setR(boundaryLine.getR())
                .setX(boundaryLine.getX())
                .setFictitious(boundaryLine.isFictitious())
                .setG1(fromXNode ? g : 0)
                .setG2(fromXNode ? 0 : g)
                .setB1(fromXNode ? b : 0)
                .setB2(fromXNode ? 0 : b)
                .add();

        final CurrentLimitsAdder currentLimitsAdder = (
                fromXNode ? line.getOrCreateSelectedOperationalLimitsGroup1() : line.getOrCreateSelectedOperationalLimitsGroup2()
        ).newCurrentLimits();

        boundaryLine.getCurrentLimits()
                .map(LoadingLimits::getPermanentLimit)
                .map(currentLimitsAdder::setPermanentLimit)
                .ifPresent(CurrentLimitsAdder::add);

        Optional.ofNullable(boundaryLine.getProperty(ELEMENT_NAME_PROPERTY))
                .ifPresent(name -> line.setProperty(ELEMENT_NAME_PROPERTY, name));

    }

    private String getLineName(final String idBusA,
                               final String idBusB,
                               final boolean isFromAToB) {
        return String.format(LINE_ID_FORMAT, isFromAToB ? idBusA : idBusB, isFromAToB ? idBusB : idBusA);
    }

    private String getBusId(final Terminal terminal) {
        return getConnectedBusIdOrElse(terminal, getConnectableBusId(terminal));
    }

    private String getConnectedBusIdOrElse(final Terminal terminal,
                                           final String defaultValue) {
        return terminal.isConnected() ?
                terminal.getBusBreakerView().getBus().getId() :
                defaultValue;
    }

    private String getConnectableBusId(final Terminal terminal) {
        return terminal.getBusBreakerView().getConnectableBus().getId();
    }

    private Substation createDefaultSubstation(final String substationId) {
        return network.newSubstation()
                .setId(substationId)
                .setCountry(IT)
                .add();
    }

    private VoltageLevel createDefaultVoltageLevel(final BoundaryLine boundaryLine,
                                                   final Substation substation) {
        return substation.newVoltageLevel()
                .setId(toItalianElementId(boundaryLine, VOLTAGE_LEVEL_ID_LENGTH))
                .setNominalV(boundaryLine.getTerminal().getVoltageLevel().getNominalV())
                .setTopologyKind(BUS_BREAKER)
                .add();
    }

    private String toItalianElementId(final BoundaryLine boundaryLine,
                                      final int endIndex) {
        return toCountryElementId(UcteCountryCode.IT, boundaryLine.getPairingKey(), endIndex);
    }

}
