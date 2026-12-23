/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.merging.process.target_net_positions;

import com.farao_community.farao.ce_merging.common.config.CeMergingConfiguration;
import com.farao_community.farao.ce_merging.merging.process.target_net_positions.balances_adjustment.AreaNetPosition;
import com.farao_community.farao.ce_merging.merging.process.target_net_positions.balances_adjustment.BalancesAdjustmentTarget;
import com.farao_community.farao.ce_merging.merging.task.MergingTaskRepository;
import com.farao_community.farao.ce_merging.merging.task.entities.Artifacts;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import org.junit.jupiter.api.Test;
import test_utils.TaskTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.ALEGRO_NET_POSITIONS;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.BALANCES_ADJUSTMENT_TARGET_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.BCI_OUTPUT_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.IGMS_NET_POSITIONS_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.REFERENCE_PROGRAM_FORECAST_FILE;
import static com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType.TGM_FILE_AFTER_RECESSIVITY;
import static org.assertj.core.api.Assertions.assertThat;
import static test_utils.CeTestUtils.getTestConfiguration;
import static test_utils.CeTestUtils.mockMergingTaskRepository;
import static test_utils.CeTestUtils.mockSavedFile;
import static test_utils.CeTestUtils.stringPathOf;

class TargetNetPositionsCalculationServiceTest {
    private static final String RESOURCES_PATH = stringPathOf("targetNetPositionCalculation") + "/";
    private static final String IGMS_NET_POSITIONS_FILENAME = "igmsNetPositions.json";
    private static final String BCI_OUTPUT_FILENAME = "bciOutputs.json";
    private static final String FORECAST_REFERENCE_PROGRAM_FILENAME = "forecastReferenceProgram.json";
    private static final String ALEGRO_NET_POSITIONS_FILENAME = "alegroNetPositions.json";
    private static final String RECESSIVITY_FILENAME = "20260123_0130_2D5_UX0_RECESSIVITY_APPLIED.uct";
    private static final OffsetDateTime TARGET_DATE = OffsetDateTime.of(2026, 1, 23, 10, 0, 0, 0, ZoneOffset.UTC);

    private static final List<AreaNetPosition> EXPECTED_NET_POSITIONS = List.of(
            new AreaNetPosition("AL", 700.0),
            new AreaNetPosition("AT", -2500.0),
            new AreaNetPosition("BA", 40.0),
            new AreaNetPosition("BE", -3275.999999691833),
            new AreaNetPosition("BG", -1000.0),
            new AreaNetPosition("CH", -3000.0),
            new AreaNetPosition("CY", 0.0),
            new AreaNetPosition("CZ", 1000.0),
            new AreaNetPosition("DE", 3714.9700029970536),
            new AreaNetPosition("DK", 2169.50000181079),
            new AreaNetPosition("ES", 3603.799999995228),
            new AreaNetPosition("FR", 9116.233999930282),
            new AreaNetPosition("GB", 0.0),
            new AreaNetPosition("GR", 630.9999994078805),
            new AreaNetPosition("HR", -600.0),
            new AreaNetPosition("HU", -1500.0),
            new AreaNetPosition("IS", 0.0),
            new AreaNetPosition("IT", -4887.49999999994),
            new AreaNetPosition("LT", 0.0),
            new AreaNetPosition("MA", 0.0),
            new AreaNetPosition("MD", -200.0),
            new AreaNetPosition("ME", 162.0),
            new AreaNetPosition("MK", -400.0),
            new AreaNetPosition("NL", 1665.0000000754983),
            new AreaNetPosition("NO", 0.0),
            new AreaNetPosition("PL", 38.20000000567177),
            new AreaNetPosition("PT", -700.0),
            new AreaNetPosition("RO", -500.0),
            new AreaNetPosition("RS", -200.0),
            new AreaNetPosition("SE", 0.0),
            new AreaNetPosition("SI", -500.0),
            new AreaNetPosition("SK", 100.0),
            new AreaNetPosition("TR", 100.0),
            new AreaNetPosition("UA", -1000.0),
            new AreaNetPosition("XK", -200.0)
    );

    CeMergingConfiguration configuration = getTestConfiguration();
    MergingTaskRepository repository = mockMergingTaskRepository();

    TargetNetPositionsCalculationService service = new TargetNetPositionsCalculationService(repository, configuration);

    @Test
    void computeTargetNetPositions() throws IOException {
        final MergingTask taskEntity = getMergingTaskEntityWithoutVirtualHubsShifting();

        service.computeTargetNetPositions(taskEntity);

        final BalancesAdjustmentTarget balancesAdjustmentTarget = taskEntity.getArtifact(BALANCES_ADJUSTMENT_TARGET_FILE, BalancesAdjustmentTarget.class);

        final List<AreaNetPosition> actualNetPositions = balancesAdjustmentTarget.getNetPositions();

        assertThat(actualNetPositions).containsExactlyInAnyOrderElementsOf(EXPECTED_NET_POSITIONS);
    }

    private MergingTask getMergingTaskEntityWithoutVirtualHubsShifting() throws IOException {
        final MergingTask taskEntity = new MergingTask();
        taskEntity.getInputs().setTargetDate(TARGET_DATE);

        taskEntity.setArtifacts(Artifacts.from(Map.of(
                IGMS_NET_POSITIONS_FILE, mockSavedFile(IGMS_NET_POSITIONS_FILENAME, RESOURCES_PATH),
                BCI_OUTPUT_FILE, mockSavedFile(BCI_OUTPUT_FILENAME, RESOURCES_PATH),
                REFERENCE_PROGRAM_FORECAST_FILE, mockSavedFile(FORECAST_REFERENCE_PROGRAM_FILENAME, RESOURCES_PATH),
                ALEGRO_NET_POSITIONS, mockSavedFile(ALEGRO_NET_POSITIONS_FILENAME, RESOURCES_PATH),
                TGM_FILE_AFTER_RECESSIVITY, mockSavedFile(RECESSIVITY_FILENAME, RESOURCES_PATH))
        ));
        TaskTestUtils.setTaskDefaultConfigurations(taskEntity);
        final MergingTask savedTask = repository.save(taskEntity);
        Files.createDirectories(Paths.get(configuration.getArtifactsDirectoryPath(savedTask)));
        return savedTask;
    }
}
