/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.post_process.ref_prog;

import com.farao_community.farao.ce_merging.common.exception.CeMergingException;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositions;
import com.farao_community.farao.ce_merging.global_grid_configurations.model.entity.BecByBoundary;
import com.farao_community.farao.ce_merging.global_grid_configurations.model.entity.BecCoefficients;
import com.farao_community.farao.ce_merging.global_grid_configurations.model.entity.Border;
import com.farao_community.farao.ce_merging.global_grid_configurations.model.entity.RegionConfiguration;
import com.farao_community.farao.ce_merging.merging.process.base_case_improvement.data.FlowByAreaMap;
import com.farao_community.farao.ce_merging.merging.process.base_case_improvement.data.inputs.ReferenceExchangeData;
import com.farao_community.farao.ce_merging.merging.process.base_case_improvement.data.inputs.ReferenceProgram;
import com.farao_community.farao.ce_merging.merging.process.final_cgm_result.FinalCgmResult;
import com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.InternalBiddingZonesManager;
import com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.ItalianBiddingZone;
import com.farao_community.farao.ce_merging.merging.task.entities.BorderDirectionRecord;
import com.farao_community.farao.ce_merging.merging.task.entities.Configurations;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.farao_community.farao.ce_merging.merging.task.entities.VirtualHubRecord;
import com.farao_community.farao.ce_merging.xsd.internal_bidding_zones.InternalTieLineType;
import com.farao_community.farao.ce_merging.xsd.ref_prog.PublicationDocument;
import com.powsybl.loadflow.LoadFlow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileNotFoundException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.farao_community.farao.ce_merging.common.util.CountryCodeUtils.mapDk1ToDk;
import static com.farao_community.farao.ce_merging.common.util.CountryCodeUtils.mapItBzToIt;
import static com.farao_community.farao.ce_merging.merging.process.base_case_improvement.data.FlowByAreaMap.toFlowByAreaMap;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.ItalianBiddingZone.isCrossedBy;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.ItalianBiddingZone.isItalianBiddingZone;
import static com.farao_community.farao.ce_merging.merging.process.internal_bidding_zones.ItalianBiddingZone.isItalianBiddingZoneEic;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.CGM_NET_POSITIONS_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.REFERENCE_PROGRAM_FORECAST_FILE;
import static com.powsybl.iidm.network.Country.IT;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

public final class RefProgCalculator {
    private static final Logger LOGGER = LoggerFactory.getLogger(RefProgCalculator.class);
    private final MergingTask task;
    private final Map<Border, Double> virtualHubsExchanges = new HashMap<>();
    private final Map<Border, Double> acExchanges = new HashMap<>();
    private final ReferenceProgram referenceProgram;
    private final FinalCgmResult finalCgmResult;
    private final List<BorderDirectionRecord> borderDirections;
    private final RegionConfiguration regionConfiguration;
    private final List<VirtualHubRecord> virtualHubs;
    private final List<BecByBoundary> sharingKeysBEC;
    private final FlowByAreaMap acNetPositionOutCountry;
    private final Map<String, NetPositions> npByCountry;
    private final InternalBiddingZonesManager biddingZonesManager;
    private final List<BorderDirectionRecord> itaInternalBorderDirections;

    public static RefProgCalculator with(final MergingTask task,
                                         final Supplier<LoadFlow.Runner> runnerSupplier) throws FileNotFoundException {
        return new RefProgCalculator(task, runnerSupplier);
    }

    private RefProgCalculator(final MergingTask task,
                              final Supplier<LoadFlow.Runner> runnerSupplier) throws FileNotFoundException {
        this.task = task;
        final Configurations configurations = task.getConfigurations();
        referenceProgram = task.getArtifact(REFERENCE_PROGRAM_FORECAST_FILE, ReferenceProgram.class);
        finalCgmResult = task.getArtifact(CGM_NET_POSITIONS_FILE, FinalCgmResult.class);
        borderDirections = configurations.getBorderDirectionRecords();
        regionConfiguration = configurations.getRegionConfiguration();
        virtualHubs = configurations.getVirtualHubList();
        sharingKeysBEC = configurations.getBecMatrixConfig();
        acNetPositionOutCountry = regionConfiguration.getAreasIn().values().stream().collect(toFlowByAreaMap(identity(), this::computeAcNetPositionOutCountry));
        npByCountry = finalCgmResult.getNetPositionsResults().getNetPositionsByCountryMap();
        this.biddingZonesManager = new InternalBiddingZonesManager(task, runnerSupplier);
        itaInternalBorderDirections = borderDirections.stream()
                .filter(border -> isInternalItalianExchange(border.getBorderFrom(), border.getBorderTo()))
                .toList();
    }

    public PublicationDocument computeRefProg() {
        borderDirections.forEach(this::addBorderExchange);
        addSplitItalianExchanges();
        final RefProgResult refProgResult = new RefProgResult(referenceProgram.getDailyTimeInterval(),
                                                              acExchanges,
                                                              virtualHubsExchanges);
        return FinalRefProgBuilder.buildFinalRefProgResult(refProgResult, task);
    }

    private void addBorderExchange(final BorderDirectionRecord borderDirection) {
        final String borderFrom = mapDk1ToDk(borderDirection.getBorderFrom());
        final String borderTo = mapDk1ToDk(borderDirection.getBorderTo());
        final Optional<VirtualHubRecord> optVirtualHub = findVirtualHub(borderFrom, borderTo);

        LOGGER.info("------ Calculating {}-{} exchange", borderFrom, borderTo);
        if (optVirtualHub.isPresent()) {
            addVirtualHubExchange(optVirtualHub.get());
        } else if (isInternalItalianExchange(borderFrom, borderTo)) {
            addInternalItalianExchange(borderFrom, borderTo);
        } else if (isNonCeExchange(borderFrom, borderTo)) {
            addNonCeExchange(toEicCode(borderFrom), toEicCode(borderTo));
        } else if (isCeExchange(borderFrom, borderTo)) {
            addCeExchange(toEicCode(borderFrom), toEicCode(borderTo));
        } else {
            throw new CeMergingException("Border direction from " + borderFrom + " to " + borderTo + " defined in VH config is not supported");
        }
    }

    private String toEicCode(final String country) {
        final String eicCode = Optional.ofNullable(regionConfiguration.getAreasAll().get(country))
                .orElse(isItalianBiddingZone(country) ? ItalianBiddingZone.valueOf(country).getEic() : null);
        if (eicCode == null) {
            throw new CeMergingException("EIC code cannot be found for country: " + country);
        }
        return eicCode;
    }

    private boolean isInternalItalianExchange(final String borderFrom,
                                              final String borderTo) {
        return isItalianBiddingZone(borderFrom) && isItalianBiddingZone(borderTo);
    }

    private boolean isNonCeExchange(final String borderFrom,
                                    final String borderTo) {
        return regionConfiguration.getAreasOut().keySet().stream()
                .anyMatch(country -> borderFrom.equals(country) || borderTo.equals(country));
    }

    private boolean isCeExchange(final String borderFrom,
                                 final String borderTo) {
        final Map<String, String> areasIn = regionConfiguration.getAreasIn();
        return areasIn.containsKey(mapItBzToIt(borderFrom)) && areasIn.containsKey(mapItBzToIt(borderTo));
    }

    private void addVirtualHubExchange(final VirtualHubRecord virtualHub) {

        final double flow = getVirtualHubsExchangesFromCgm().getOrDefault(virtualHub.getNodeName(), 0.);
        LOGGER.info("Exchange with virtual hub : {} MW", (int) flow);

        virtualHubsExchanges.put(new Border(virtualHub.getRelatedMaEic(), virtualHub.getEic()), flow);
    }

    private void addNonCeExchange(final String eicFrom,
                                  final String eicTo) {
        final double flow = getExchangeFromRefProg(mapItaBzToItaCountry(eicFrom), mapItaBzToItaCountry(eicTo)).getFlow();
        LOGGER.info("Exchange outside CE zone: {} MW", (int) flow);
        acExchanges.put(new Border(eicFrom, eicTo), flow);
    }

    private void addInternalItalianExchange(final String borderFrom,
                                            final String borderTo) {
        final ItalianBiddingZone from = ItalianBiddingZone.valueOf(borderFrom);
        final ItalianBiddingZone to = ItalianBiddingZone.valueOf(borderTo);

        LOGGER.info("Italian internal exchange :");
        acExchanges.put(new Border(from.getEic(), to.getEic()),
                        biddingZonesManager.getTotalFlow(from, to));

    }

    private void addSplitItalianExchanges() {
        biddingZonesManager
                .getBiddingZoneData()
                .getInternalTieLines()
                .getInternalTieLine()
                .stream()
                .filter(line -> itaInternalBorderDirections.stream().noneMatch(isCrossedBy(line)))
                .forEach(this::handleOrphanInternalTieLine);
    }

    private void handleOrphanInternalTieLine(final InternalTieLineType internalTieLine) {
        final String bzFrom = internalTieLine.getBiddingZoneFrom().getValue();
        final String bzTo = internalTieLine.getBiddingZoneTo().getValue();

        final List<SplitItalianExchange> possibleSplits = findPossibleSplits(bzFrom, bzTo);

        if (possibleSplits.isEmpty()) {
            LOGGER.warn("No bidding zone found between {} and {}", bzFrom, bzTo);
        } else if (possibleSplits.size() > 1) {
            throw new CeMergingException("There should be at most one region between %s and %s"
                                                 .formatted(bzFrom, bzTo));
        } else {
            addSplitItalianExchange(internalTieLine, bzFrom, bzTo, possibleSplits.getFirst());
        }
    }

    private static List<SplitItalianExchange> findPossibleSplits(final String bzFrom,
                                                                 final String bzTo) {
        //TODO
        final Stream<SplitItalianExchange> sameDirection = Optional.ofNullable(outToIn.get(bzFrom))
                .stream()
                .flatMap(List::stream)
                .filter(middleRegion -> outToIn.get(middleRegion).contains(bzTo))
                .map(middleRegion -> new SplitItalianExchange(middleRegion, false));

        final Stream<SplitItalianExchange> oppositeDirection = Optional.ofNullable(inToOut.get(bzFrom))
                .stream()
                .flatMap(List::stream)
                .filter(middleRegion -> outToIn.get(middleRegion).contains(bzTo))
                .map(middleRegion -> new SplitItalianExchange(middleRegion, true));

        return Stream.concat(sameDirection, oppositeDirection).toList();
    }

    private void addSplitItalianExchange(final InternalTieLineType internalTieLine,
                                         final String bzFrom,
                                         final String bzTo,
                                         final SplitItalianExchange split) {

        final String middleRegion = split.middleRegion();
        final double unsigned = biddingZonesManager.getFlow(internalTieLine);
        final double tieLineFlow = split.reversed() ? -unsigned : unsigned;

        LOGGER.info("Border direction {}-{} is not present in configuration - adding flow {} to {}-{} and {}-{}",
                    bzFrom, bzTo, tieLineFlow, bzFrom, middleRegion, middleRegion, bzTo);

        putOrAddAcExchange(getEic(split.reversed() ? bzTo : bzFrom), getEic(middleRegion), tieLineFlow);
        putOrAddAcExchange(getEic(middleRegion), getEic(split.reversed() ? bzFrom : bzTo), tieLineFlow);
    }

    private String getEic(final String itaBzCode) {
        return ItalianBiddingZone.valueOf(itaBzCode).getEic();
    }

    private void putOrAddAcExchange(final String outEic,
                                    final String inEic,
                                    final double flow) {
        final Border border = new Border(outEic, inEic);
        acExchanges.put(border, acExchanges.getOrDefault(border, 0.) + flow);
    }

    private record SplitItalianExchange(String middleRegion, boolean reversed) {
    }

    private void addCeExchange(final String eicFrom,
                               final String eicTo) {

        // same if not Italy
        final Border realBorder = new Border(eicFrom, eicTo);
        final Border bexBorder = new Border(mapItaBzToItaCountry(eicFrom), mapItaBzToItaCountry(eicTo));

        LOGGER.info("Exchange within CE zone : summing BEX coefficient x (NP without VH - AC flows outside country)");
        final double flow = getBexFactors(bexBorder)
                .getCoefficientByCountry()
                .stream()
                .mapToDouble(this::getBorderExchange)
                .sum();

        acExchanges.put(realBorder, flow);
    }

    private String mapItaBzToItaCountry(final String eic) {
        if (isItalianBiddingZoneEic(eic)) {
            return regionConfiguration.getAreasAll().get(IT.name());
        } else {
            return eic;
        }
    }

    private double getBorderExchange(final BecCoefficients becCoefficients) {
        final String country = becCoefficients.getCountryCode();
        final NetPositions netPositions = npByCountry.get(country);
        final double globalWithoutVirtualHubs = netPositions.getGlobalNetPosition().getWithoutVirtualHubs();
        final double acNetPositionOutsideCountry = acNetPositionOutCountry.getOrZero(toEicCode(country));
        LOGGER.info("[{}] Adding {}x({}-{}) to border exchanges",
                    country, becCoefficients.getCoefficient(),
                    (int) globalWithoutVirtualHubs, (int) acNetPositionOutsideCountry);
        return becCoefficients.getCoefficient() * (globalWithoutVirtualHubs - acNetPositionOutsideCountry);
    }

    private Optional<VirtualHubRecord> findVirtualHub(final String borderFrom,
                                                      final String borderTo) {
        return virtualHubs.stream()
                .filter(vh -> vh.getCode().equals(borderFrom) || vh.getCode().equals(borderTo))
                .findAny();
    }

    private Map<String, Double> getVirtualHubsExchangesFromCgm() {
        return finalCgmResult.getNetPositionsResults()
                .getNetPositionsByCountryMap()
                .values()
                .stream()
                .map(NetPositions::getVirtualHubsExchanges)
                .map(Map::entrySet)
                .flatMap(Set::stream)
                .collect(toMap(Map.Entry::getKey,
                               Map.Entry::getValue,
                               (a, b) -> b));
    }

    private ReferenceExchangeData getExchangeFromRefProg(final String eicFrom,
                                                         final String eicTo) {
        return referenceProgram.getReferenceExchangeDataList()
                .stream()
                .filter(exc -> exc.flowsBetween(eicFrom, eicTo))
                .findFirst()
                .orElseThrow(() -> new CeMergingException("Unable to find the exchange from " + eicFrom + " to " + eicTo + " in the reference program"));
    }

    private BecByBoundary getBexFactors(final Border border) {
        return sharingKeysBEC.stream()
                .filter(becByBoundary -> border.equals(becByBoundary.getBorder()))
                .findFirst()
                .orElseThrow(() -> new CeMergingException("Unable to find border between " + border.getOutArea() + " and " + border.getInArea() + " in Border Exchanges Sharing Keys"));
    }

    private double computeAcNetPositionOutCountry(final String countryEic) {
        return referenceProgram.getReferenceExchangeDataList()
                .stream()
                .filter(isAcExchangeWith(countryEic))
                .mapToDouble(exc -> exc.getAreaOutId().equals(countryEic) ? exc.getFlow() : -exc.getFlow())
                .sum();
    }

    private Predicate<ReferenceExchangeData> isAcExchangeWith(final String countryEic) {
        return r -> r.getAreaOutId().equals(countryEic) && isOutsideRegion(r.getAreaInId()) ||
                    r.getAreaInId().equals(countryEic) && isOutsideRegion(r.getAreaOutId());
    }

    private boolean isOutsideRegion(final String area) {
        final String regionId = regionConfiguration.getId();
        final Map<String, String> areasAll = regionConfiguration.getAreasAll();

        return !regionId.equals(area) && areasAll.containsValue(area);
    }
}
