/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package test_utils;

import com.farao_community.farao.ce_merging.common.config.CeMergingConfiguration;
import com.farao_community.farao.ce_merging.common.exception.CeMergingException;
import com.farao_community.farao.ce_merging.common.exception.ServiceIOException;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositions;
import com.farao_community.farao.ce_merging.common.model.netpositions.NetPositionsValues;
import com.farao_community.farao.ce_merging.daily_merging.DailyMergingRepository;
import com.farao_community.farao.ce_merging.daily_merging.entities.DailyMergingTask;
import com.farao_community.farao.ce_merging.global_grid_configurations.repository.BECKeyConfigurationRepository;
import com.farao_community.farao.ce_merging.global_grid_configurations.repository.HvdcAlignmentConfigurationRepository;
import com.farao_community.farao.ce_merging.global_grid_configurations.repository.RegionConfigurationRepository;
import com.farao_community.farao.ce_merging.global_grid_configurations.repository.VirtualHubsConfigurationRepository;
import com.farao_community.farao.ce_merging.global_grid_configurations.repository.XNodeConfigurationRepository;
import com.farao_community.farao.ce_merging.merging.post_process.merging_supervisor_logs.LoggingEventRepository;
import com.farao_community.farao.ce_merging.merging.task.MergingTaskRepository;
import com.farao_community.farao.ce_merging.merging.task.dto.MergingTaskDto;
import com.farao_community.farao.ce_merging.merging.task.entities.Artifacts;
import com.farao_community.farao.ce_merging.merging.task.entities.IgmData;
import com.farao_community.farao.ce_merging.merging.task.entities.Inputs;
import com.farao_community.farao.ce_merging.merging.task.entities.MergingTask;
import com.farao_community.farao.ce_merging.merging.task.entities.Outputs;
import com.farao_community.farao.ce_merging.merging.task.entities.SavedFile;
import com.farao_community.farao.ce_merging.merging.task.enums.ArtifactType;
import com.farao_community.farao.ce_merging.merging.task.enums.TaskStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.commons.report.TypedValue;
import com.powsybl.iidm.network.Boundary;
import com.powsybl.iidm.network.BoundaryLine;
import com.powsybl.iidm.network.Country;
import com.powsybl.iidm.network.Line;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.Substation;
import com.powsybl.iidm.network.Terminal;
import com.powsybl.iidm.network.TwoSides;
import com.powsybl.iidm.network.VoltageLevel;
import com.powsybl.loadflow.LoadFlow;
import com.powsybl.loadflow.LoadFlowParameters;
import com.powsybl.loadflow.LoadFlowResult;
import com.powsybl.loadflow.LoadFlowRunParameters;
import org.assertj.core.api.ThrowableAssert;
import org.springframework.data.repository.CrudRepository;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.farao_community.farao.ce_merging.common.CeMergingConstants.ELEMENT_NAME_PROPERTY;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.EMPTY;
import static com.farao_community.farao.ce_merging.common.CeMergingConstants.ONE;
import static com.farao_community.farao.ce_merging.merging.task.enums.TaskStatus.CREATED;
import static com.farao_community.farao.ce_merging.merging.task.enums.TaskStatus.SUCCESS;
import static com.powsybl.iidm.network.ComponentConstants.MAIN_NUM;
import static com.powsybl.loadflow.LoadFlowResult.ComponentResult.Status.CONVERGED;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.ZoneOffset.UTC;
import static java.util.Collections.singletonList;
import static org.apache.commons.io.FileUtils.readFileToByteArray;
import static org.apache.commons.io.FileUtils.readFileToString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class CeTestUtils {

    public static final String INPUTS_ZIP_NAME = "inputs.zip";
    public static final String INPUTS = "request-metadata/inputs.zip";
    public static final String METADATA = "request-metadata/metadata.json";
    public static final String MIME_ZIP = "application/zip";
    public static final Long ID_1 = 1L;
    public static final Long ID_2 = 2L;
    public static final OffsetDateTime BEGINNING_OF_2000 = OffsetDateTime.of(2000, 1, 1,
                                                                             12, 0, 0, 0,
                                                                             UTC);
    public static final ServiceIOException S_IO_EXCEPTION = new ServiceIOException("Test");
    private static final Class<CeTestUtils> THIS = CeTestUtils.class;
    private static final String DEFAULT_FILE = "blank.file";
    private static final String PATH_SEPARATOR = "/";
    private static final String MOCK = "mock";

    private CeTestUtils() {
        // utility class
    }

    public static DailyMergingRepository mockDailyMergingRepository() {
        final DailyMergingRepository repository = mock(DailyMergingRepository.class);
        stubSave(repository, task -> task.setId(ID_1));
        return repository;
    }

    public static MergingTaskRepository mockMergingTaskRepository() {
        final MergingTaskRepository repository = mock(MergingTaskRepository.class);
        stubSave(repository, task -> task.setId(ID_1));
        return repository;
    }

    public static LoggingEventRepository mockLoggingEventRepository() {
        final LoggingEventRepository repository = mock(LoggingEventRepository.class);
        stubSave(repository, event -> event.setEventId(ID_1));
        return repository;
    }

    public static BECKeyConfigurationRepository mockBECKeyConfigurationRepository() {
        final BECKeyConfigurationRepository repository = mock(BECKeyConfigurationRepository.class);
        stubSave(repository, record -> record.setId(ONE));
        return repository;
    }

    public static HvdcAlignmentConfigurationRepository mockHvdcAlignmentConfigurationRepository() {
        final HvdcAlignmentConfigurationRepository repository = mock(HvdcAlignmentConfigurationRepository.class);
        stubSave(repository, record -> record.setId(ONE));
        return repository;
    }

    public static RegionConfigurationRepository mockRegionConfigurationRepository() {
        final RegionConfigurationRepository repository = mock(RegionConfigurationRepository.class);
        stubSave(repository, record -> record.setId(ONE));
        return repository;
    }

    public static VirtualHubsConfigurationRepository mockVirtualHubsConfigurationRepository() {
        final VirtualHubsConfigurationRepository repository = mock(VirtualHubsConfigurationRepository.class);
        stubSave(repository, record -> record.setId(ONE));
        return repository;
    }

    public static XNodeConfigurationRepository mockXNodeConfigurationRepository() {
        final XNodeConfigurationRepository repository = mock(XNodeConfigurationRepository.class);
        stubSave(repository, record -> record.setId(ONE));
        return repository;
    }

    private static <T, ID> void stubSave(final CrudRepository<T, ID> repository,
                                         final Consumer<T> assignId) {
        when(repository.save(any())).thenAnswer(invocation -> {
            final T entity = invocation.getArgument(0);
            assignId.accept(entity);
            return entity;
        });
    }

    public static Path pathOf(final String fileName) {
        return Paths.get(Optional.ofNullable(THIS.getResource(PATH_SEPARATOR + fileName))
                                 .orElse(THIS.getResource(PATH_SEPARATOR + DEFAULT_FILE))
                                 .getPath());
    }

    public static IgmData getIgm(final String path) {
        final String countryCode = path.substring(path.length() - 7, path.length() - 5);
        final IgmData igm = new IgmData();
        igm.setCountry(countryCode);
        igm.setIgmFilePath(stringPathOf(path));
        final SavedFile file = new SavedFile();
        file.setPath(stringPathOf(path));
        final boolean hasFolder = path.lastIndexOf(PATH_SEPARATOR) > 0;
        file.setOriginalName(hasFolder ? path.split(PATH_SEPARATOR)[1] : path.replace(PATH_SEPARATOR, EMPTY));
        file.setLocation(hasFolder ? path.split(PATH_SEPARATOR)[0] : ".");
        igm.setIgmFile(file);

        return igm;
    }

    public static void assertSumEquals(final double expectedSum,
                                       final Map<String, Double> toSum) {
        assertEquals(toSum.values().stream().mapToDouble(v -> v).sum(), expectedSum, 0.1);
    }

    public static String stringPathOf(final String fileName) {
        return pathOf(fileName).toString();
    }

    public static String stringify(final Object object) throws JsonProcessingException {
        return new ObjectMapper().writeValueAsString(object);
    }

    public static byte[] byteContentOf(final String fileName) {
        try {
            return readFileToByteArray(new File(stringPathOf(fileName)));
        } catch (final Exception e) {
            return new byte[0];
        }
    }

    public static String stringContentOf(final String fileName) {
        try {
            return readFileToString(new File(stringPathOf(fileName)), UTF_8);
        } catch (final Exception e) {
            return "";
        }
    }

    public static MergingTask anyTask() {
        return any(MergingTask.class);
    }

    public static SavedFile anyFile() {
        return any(SavedFile.class);
    }

    public static MergingTask createMockTask(final long id,
                                             final Inputs inputs,
                                             final Artifacts artifacts) {
        return createMockTask(id, inputs, artifacts, CREATED);
    }

    public static MergingTask createMockTask(final long id,
                                             final Inputs inputs,
                                             final Artifacts artifacts,
                                             final TaskStatus status) {
        final MergingTask task = taskWithIdAndStatus(id, status);
        if (inputs.getTargetDate() == null) {
            inputs.setTargetDate(BEGINNING_OF_2000);
        }
        task.setInputs(inputs);
        task.setArtifacts(artifacts);
        task.setOutputs(new Outputs());

        return task;
    }

    public static Artifacts singletonArtifact(final ArtifactType type,
                                              final String name) {
        final Artifacts artifacts = new Artifacts();
        artifacts.putFile(type, new SavedFile(name, name, MOCK));
        return artifacts;
    }

    public static Artifacts withArtifact(final ArtifactType type,
                                              final String name,
                                         final String path) {
        final Artifacts artifacts = new Artifacts();
        artifacts.putFile(type, mockSavedFile(name, path));
        return artifacts;
    }

    public static Inputs singletonIgmInputs(final Country country,
                                            final String igmPath) {
        return singletonIgmInputs(country.name(), igmPath);
    }

    public static void createTempFolders(final MergingTask task,
                                         final Path tempDir,
                                         final CeMergingConfiguration configuration) {
        try {
            Files.createDirectories(tempDir.resolve(Paths.get(configuration.getInputsDirectoryPath(task))));
            Files.createDirectories(tempDir.resolve(Paths.get(configuration.getArtifactsDirectoryPath(task))));
            Files.createDirectories(tempDir.resolve(Paths.get(configuration.getOutputsDirectoryPath(task))));
        } catch (IOException e) {
            throw new CeMergingException(e.getMessage());
        }

    }

    public static Inputs singletonIgmInputs(final String country,
                                            final String igmPath) {
        final Inputs inputs = new Inputs();
        final IgmData igmData = new IgmData();
        igmData.setCountry(country);
        igmData.setIgmFilePath(igmPath);
        inputs.setIgms(singletonList(igmData));
        return inputs;
    }

    public static Inputs withTargetDateAndIgms(final String targetDate,
                                               final Map<String, String> igmPathByCountry) {
        final Inputs inputs = new Inputs();
        inputs.setTargetDate(OffsetDateTime.parse(targetDate));

        inputs.setIgms(igmPathByCountry.entrySet().stream()
                               .map(CeTestUtils::fromMapEntry)
                               .toList());
        return inputs;
    }

    private static IgmData fromMapEntry(final Map.Entry<String, String> entry) {
        final IgmData igmData = new IgmData();
        igmData.setCountry(entry.getKey());
        igmData.setIgmFilePath(entry.getValue());
        return igmData;
    }

    public static MergingTask taskWithIdAndStatus(final long id,
                                                  final TaskStatus status) {
        final MergingTask task = new MergingTask();
        task.setId(id);
        task.setArchiveFileOriginalName(INPUTS_ZIP_NAME);
        task.setStatus(status);
        final Inputs inputs = new Inputs();
        inputs.setTargetDate(BEGINNING_OF_2000);
        task.setInputs(inputs);
        task.setArtifacts(new Artifacts());
        task.setOutputs(new Outputs());
        TaskTestUtils.setTaskDefaultConfigurations(task);

        return task;
    }

    public static MergingTask mockTaskWithCgmResult(final String targetDate,
                                                    final String cgmPath) {
        final String[] path = cgmPath.split("/");
        final SavedFile cgmOutput = new SavedFile(path[path.length - 1], THIS.getResource(cgmPath).getPath(), "mock");
        final MergingTask task = new MergingTask();
        final Outputs outputs = new Outputs();
        outputs.setCgm(cgmOutput);
        task.setOutputs(outputs);
        final Inputs inputs = new Inputs();
        inputs.setTargetDate(OffsetDateTime.parse(targetDate));
        task.setInputs(inputs);
        task.setStatus(SUCCESS);

        return task;
    }

    public static MergingTask mockTaskWithRefProgResult(final String targetDate,
                                                        final String refProgPath) {
        final String[] path = refProgPath.split("/");
        final SavedFile refProg = new SavedFile(path[path.length - 1], THIS.getResource(refProgPath).getPath(), "mock");
        final MergingTask task = new MergingTask();
        final Outputs outputs = new Outputs();
        outputs.setRefProg(refProg);
        task.setOutputs(outputs);
        final Inputs inputs = new Inputs();
        inputs.setTargetDate(OffsetDateTime.parse(targetDate));
        task.setInputs(inputs);
        task.setStatus(SUCCESS);

        return task;
    }

    public static DailyMergingTask dailyTaskWithId(final long id) {
        final DailyMergingTask dailyMergingTask = new DailyMergingTask();
        dailyMergingTask.setId(id);
        return dailyMergingTask;
    }

    public static MergingTaskDto taskDtoWithIdAndStatus(final long id,
                                                        final TaskStatus status) {
        final MergingTaskDto task = new MergingTaskDto();
        task.setId(id);
        task.setStatus(status);

        return task;
    }

    public static TypedValue mockTypedValue(final String stringValue) {
        final TypedValue mockValue = mock(TypedValue.class);
        when(mockValue.toString()).thenReturn(stringValue);
        return mockValue;
    }

    public static ReportNode mockReportNode(final List<ReportNode> children,
                                            final Map<String, TypedValue> properties) {
        final ReportNode node = mock(ReportNode.class);
        when(node.getChildren()).thenReturn(children);
        properties.forEach((key, value) -> when(node.getValue(key)).thenReturn(Optional.of(value)));
        return node;
    }

    public static ReportNode mockReportNode(final Map<String, TypedValue> properties) {
        return mockReportNode(Collections.emptyList(), properties);
    }

    public static ReportNode mockReportNode(final List<ReportNode> children) {
        return mockReportNode(children, Collections.emptyMap());
    }

    // If just using Stream.of, you'd have to specify the type
    // so we use this to write more concisely
    public static Stream<ThrowableAssert.ThrowingCallable> throwers(final ThrowableAssert.ThrowingCallable... calls) {
        return Stream.of(calls);
    }

    public static OutputStream getFailingOutputStream() {
        return new OutputStream() {
            @Override
            public void write(byte[] b) throws IOException {
                throw new IOException();
            }

            @Override
            public void write(int b) throws IOException {
                throw new IOException();
            }

            @Override
            public void write(final byte[] b,
                              final int off,
                              final int len) throws IOException {
                throw new IOException();
            }
        };
    }

    public static InputStream getFailingInputStream() {
        return new InputStream() {
            public int read() throws IOException {
                throw new IOException();
            }
        };
    }

    public static LoadFlow.Runner mockLoadFlowRunner() {
        final LoadFlow.Runner mockRunner = mock(LoadFlow.Runner.class);
        final LoadFlowResult.ComponentResult componentResult = mock(LoadFlowResult.ComponentResult.class);
        when(componentResult.getStatus()).thenReturn(CONVERGED);
        when(componentResult.getSynchronousComponentNum()).thenReturn(MAIN_NUM);
        final LoadFlowResult result = mock(LoadFlowResult.class);
        when(result.getComponentResults()).thenReturn(singletonList(componentResult));

        when(mockRunner.run(any(Network.class), any(LoadFlowParameters.class))).thenReturn(result);
        when(mockRunner.run(any(Network.class), any(LoadFlowRunParameters.class))).thenReturn(result);

        return mockRunner;
    }

    public static SavedFile mockSavedFile(final String filePath) {
        final String[] splitPath = filePath.split("/");

        return new SavedFile(splitPath[splitPath.length - 1], filePath, "mock");
    }

    public static SavedFile mockSavedFile(final String fileName,
                                          final String parentPath) {
        return new SavedFile(fileName, parentPath + fileName, "mock");
    }

    public static Line mockLine(final String elementName,
                                final String nodeFrom,
                                final String nodeTo,
                                final double flow) {
        final Line line = mock(Line.class);
        final Terminal terminal1 = mock(Terminal.class);
        final Terminal terminal2 = mock(Terminal.class);
        final VoltageLevel vl1 = mock(VoltageLevel.class);
        final VoltageLevel vl2 = mock(VoltageLevel.class);

        when(line.getProperty(ELEMENT_NAME_PROPERTY)).thenReturn(elementName);
        when(line.getTerminal1()).thenReturn(terminal1);
        when(line.getTerminal2()).thenReturn(terminal2);
        when(line.getTerminal(TwoSides.ONE)).thenReturn(terminal1);
        when(line.getTerminal(TwoSides.TWO)).thenReturn(terminal2);
        when(terminal1.getVoltageLevel()).thenReturn(vl1);
        when(terminal2.getVoltageLevel()).thenReturn(vl2);
        // "perfect" line
        when(terminal1.getP()).thenReturn(flow);
        when(terminal2.getP()).thenReturn(-flow);
        when(vl1.getId()).thenReturn(nodeFrom);
        when(vl2.getId()).thenReturn(nodeTo);

        return line;
    }

    public static CeMergingConfiguration getTestConfiguration() {
        final CeMergingConfiguration mock = new CeMergingConfiguration();
        mock.setCeMergingRoot("/tmp/testFiles");
        mock.setDailyMergingRoot("/tmp/testFiles/daily");
        return mock;
    }

    public static BoundaryLine mockBoundaryLine(final String pairingKey,
                                                final double p0,
                                                final Country country) {
        final BoundaryLine boundaryLine = mock(BoundaryLine.class);
        final Terminal terminal = mock(Terminal.class);
        final VoltageLevel voltageLevel = mock(VoltageLevel.class);
        final Substation substation = mock(Substation.class);
        when(boundaryLine.getPairingKey()).thenReturn(pairingKey);
        when(boundaryLine.getP0()).thenReturn(p0);
        when(boundaryLine.getTerminal()).thenReturn(terminal);
        when(terminal.getVoltageLevel()).thenReturn(voltageLevel);
        when(terminal.isConnected()).thenReturn(true);
        when(voltageLevel.getSubstation()).thenReturn(Optional.of(substation));
        when(substation.getNullableCountry()).thenReturn(country);
        final Boundary boundary = mock(Boundary.class);
        when(boundaryLine.getBoundary()).thenReturn(boundary);
        when(boundary.getP()).thenReturn(p0);

        return boundaryLine;
    }

    public static NetPositions mockNetPositions(final double globalWithVirtualHubs,
                                                final double globalWithoutVirtualHubs,
                                                final double outBciNetPosition,
                                                final Map<String, Double> virtualHubsExchanges) {
        return new NetPositions(new NetPositionsValues(globalWithVirtualHubs, globalWithoutVirtualHubs),
                                new NetPositionsValues(0, 0),
                                outBciNetPosition,
                                new HashMap<>(virtualHubsExchanges),
                                new HashMap<>(),
                                null);
    }



}
