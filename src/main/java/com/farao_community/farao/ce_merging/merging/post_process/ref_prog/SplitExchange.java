/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

package com.farao_community.farao.ce_merging.merging.post_process.ref_prog;

import com.farao_community.farao.ce_merging.merging.task.entities.BorderDirectionRecord;

import java.util.List;
import java.util.Optional;

public record SplitExchange(String middleRegion, boolean reversed) {
    public static Optional<SplitExchange> findFirstHalf(final BorderDirectionRecord border, final String bzFrom) {
        if (border.getBorderFrom().equals(bzFrom) || border.getBorderTo().equals(bzFrom)) {
            return Optional.empty();
        }
        final boolean reversed = border.getBorderTo().equals(bzFrom);
        final String middleRegion = reversed ? border.getBorderFrom() : border.getBorderTo();
        return Optional.of(new SplitExchange(middleRegion, reversed));
    }

    public boolean hasSecondHalf(final List<BorderDirectionRecord> borders, final String bzTo) {
        return borders.stream().anyMatch(border -> border.getBorderFrom().equals(this.middleRegion) && border.getBorderTo().equals(bzTo));
    }

}
