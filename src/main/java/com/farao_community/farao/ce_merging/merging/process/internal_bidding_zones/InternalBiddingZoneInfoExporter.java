/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones;

import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.BiddingZoneType;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.BiddingZoneUCTEDocument;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.ValueElementType;
import com.google.auto.service.AutoService;
import com.powsybl.iidm.network.Bus;
import com.powsybl.iidm.network.Network;
import com.powsybl.ucte.converter.UcteExportPostProcessor;
import com.powsybl.ucte.converter.UcteExporterContext;
import com.powsybl.ucte.network.UcteCountryCode;
import com.powsybl.ucte.network.UcteNetwork;
import com.powsybl.ucte.network.UcteNode;
import org.apache.commons.collections4.list.TreeList;
import org.threeten.extra.Interval;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.farao_community.farao.ce_merging.common.util.StreamsUtils.toTreeList;
import static com.powsybl.ucte.network.UcteCountryCode.IT;
import static java.util.Comparator.naturalOrder;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toMap;

@AutoService(UcteExportPostProcessor.class)
public class InternalBiddingZoneInfoExporter implements UcteExportPostProcessor {

    public static final String ORDER_ITALIAN_NODES_BY_BIDDING_ZONE = "order-italian-nodes-by-bidding-zone";
    private static final String INTERNAL_BIDDING_ZONE_PROPERTY_KEY = "internalBiddingZone";
    private static final String UNMAPPED = "UNMAPPED";

    @Override
    public String getName() {
        return ORDER_ITALIAN_NODES_BY_BIDDING_ZONE;
    }

    private static String getZone(final Bus bus) {
        return Optional.ofNullable(bus.getProperty(INTERNAL_BIDDING_ZONE_PROPERTY_KEY)).orElse(UNMAPPED);
    }

    private static TreeMap<String, TreeList<Bus>> nodesByBiddingZone(final Network network) {
        // TreeMap/List to have the bidding zones/nodes printed in alphabetical order
        return network.getBusBreakerView().getBusStream()
                .filter(InternalBiddingZoneInfoExporter::isItalian)
                .collect(groupingBy(InternalBiddingZoneInfoExporter::getZone,
                                    TreeMap::new,
                                    mapping(identity(), toTreeList())));
    }

    private static boolean isItalian(final Bus bus) {
        return bus.getId().startsWith(String.valueOf(UcteCountryCode.IT.getUcteCode()));
    }

    private static Map<String, String> biddingZoneByNodeName(final Network network) {
        return network.getBusBreakerView().getBusStream()
                .collect(toMap(Bus::getId, InternalBiddingZoneInfoExporter::getZone));
    }

    @Override
    public void process(final Network network,
                        final UcteNetwork ucteNetwork,
                        final UcteExporterContext context) {
        final TreeMap<String, TreeList<Bus>> nodesByBz = nodesByBiddingZone(network);
        final List<String> comments = ucteNetwork.getComments();
        final TreeMap<String, Integer> nodeCountByBz = new TreeMap<>();

        nodesByBz.forEach((biddingZone, buses) -> {
            final int count = buses.size();
            comments.add("%s %d Nodes First Node: %s, Last Node: %s"
                                 .formatted(biddingZone, count, buses.getFirst(), buses.getLast()));
            nodeCountByBz.put(biddingZone, count);
        });

        comments.addFirst("Bidding zones grouped in nodes of IT: " + nodeCountByBz.entrySet()
                .stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue().toString())
                .collect(joining(", ")));
    }

    @Override
    public Optional<Comparator<UcteNode>> getNodeComparator(final Network network,
                                                            final UcteNetwork ucteNetwork,
                                                            final UcteExporterContext context) {
        return Optional.of(getZoneComparator(network).thenComparing(naturalOrder()));
    }

    private Comparator<UcteNode> getZoneComparator(final Network network) {
        final Map<String, String> bzByNodeName = biddingZoneByNodeName(network);
        // since we order within country blocks, both nodes are in the same country
        // if it is not Italy, N/A
        return (n1, n2) -> n1.getCode().getUcteCountryCode() != IT ? 0
                : bzByNodeName.get(n1.getCode().toString()).compareTo(bzByNodeName.get(n2.getCode().toString()));
    }

    public static void feedBiddingZonesInfo(final Network network,
                                            final BiddingZoneUCTEDocument biddingZoneData,
                                            final OffsetDateTime taskTargetDate) {
        biddingZoneData.getBiddingZones().getBiddingZone().stream()
                .filter(isValidAt(taskTargetDate))
                .forEach(addBiddingZoneToBuses(network));
    }

    private static Consumer<BiddingZoneType> addBiddingZoneToBuses(final Network network) {
        return biddingZone -> biddingZone.getNodeName().stream()
                .map(ValueElementType::getV)
                .map(network.getBusBreakerView()::getBus)
                .filter(Objects::nonNull)
                .forEach(bus -> bus.setProperty(INTERNAL_BIDDING_ZONE_PROPERTY_KEY, biddingZone.getArea().getV()));
    }

    private static Predicate<BiddingZoneType> isValidAt(final OffsetDateTime offsetDateTime) {
        return biddingZone -> Interval.parse(biddingZone.getTimeInterval().getV())
                .contains(offsetDateTime.toInstant());
    }

}
