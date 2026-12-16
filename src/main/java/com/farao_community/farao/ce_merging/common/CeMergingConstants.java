/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.ce_merging.common;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static com.farao_community.farao.ce_merging.daily_merging.outputs.common.SchemaLocationNamespace.RESPONSE_XSD;
import static jakarta.xml.bind.Marshaller.JAXB_FORMATTED_OUTPUT;
import static jakarta.xml.bind.Marshaller.JAXB_FRAGMENT;
import static jakarta.xml.bind.Marshaller.JAXB_NO_NAMESPACE_SCHEMA_LOCATION;
import static java.lang.Boolean.TRUE;

public final class CeMergingConstants {

    private CeMergingConstants() {
        // constants class
    }

    // app configuration
    public static final String TAG_VERSION = "1.3.0";
    public static final String CE_MERGING_URL = "/ce-merging/";
    public static final String CE_DAILY_MERGING_URL = "/daily-merging/";
    public static final String API_VERSION = "v1";
    public static final String JSON_API_MIME_TYPE = "application/vnd.api+json";
    public static final String ORIGIN_ANY = "*";
    public static final String MERGING_TASK_ID = "Merging task ID";
    public static final String TASK_NOT_RUN = "Merging task with given ID has not been run";
    public static final String OK = "200";
    public static final String CREATED = "201";
    public static final String NO_CONTENT = "204";
    public static final String BAD_REQUEST = "400";
    public static final String NOT_FOUND = "404";
    public static final String INTERNAL_ERROR = "500";
    public static final String INPUTS_DIR = "inputs";
    public static final String OUTPUTS_DIR = "outputs";
    public static final String DAILY_OUTPUTS_DIR = "daily-outputs";
    public static final String DAILY_INPUTS_DIR = "daily-inputs";
    public static final String ARTIFACTS_DIR = "artifacts";
    public static final String ARTIFACTS_TAG = "Artifacts";
    public static final String OUTPUTS_TAG = "Outputs";
    public static final String MERGING_SUPERVISOR_TAG = "Merging supervisor";
    public static final String TASK_MANAGEMENT_TAG = "Tasks management";
    public static final String GLOBAL_CONFIGURATIONS_TAG = "Global Configurations";
    public static final String TASK_CONFIGURATIONS_TAG = "Task Configurations";
    public static final String INPUTS_TAG = "Inputs";
    public static final String DAILY_TASK_MANAGEMENT_TAG = "Daily merging tasks management";
    public static final String DAILY_INPUTS_TAG = "Daily merging inputs";
    public static final String DAILY_OUTPUTS_TAG = "Daily merging outputs";
    public static final String DK_HVDC_XNODES_PROPERTY = "dk.hvdc.xnodes";
    public static final String DK_NAMING_STRATEGY = "DKNamingStrategy";
    public static final String UCTE_EXPORT_NAMING_STRATEGY_PROPERTY = "ucte.export.naming-strategy";
    public static final String MONITA_NAMING_STRATEGY = "MonitaNamingStrategy";
    public static final String PISA_NAMING_STRATEGY = "PisaNamingStrategy";
    // network
    public static final String ALEGRO_NODE_PREFIX = "XLI_OB1";
    public static final String VIRTUAL_HUB_ALEGRO_BE_NODE_NAME = "XLI_OB1B";
    public static final String VIRTUAL_HUB_ALEGRO_DE_NODE_NAME = "XLI_OB1A";
    public static final String MONITA1_ME_NODE_NAME = "XKOTR120";
    public static final String MONITA2_ME_NODE_NAME = "XKOTR220";
    public static final String XNODES_PREFIX = "X";
    public static final String ELEMENT_NAME_PROPERTY = "elementName";
    public static final int SUBSTATION_ID_LENGTH = 6;
    public static final int VOLTAGE_LEVEL_ID_LENGTH = 7;
    public static final int BUS_ID_LENGTH = 8;
    // formatting
    public static final String LINE_ID_FORMAT = "%s %s 1";
    public static final String DATE_TIME_FORMAT = "yyyyMMdd_HHmm";
    public static final String DATE_FORMAT = "yyyyMMdd";
    public static final String EMPTY = "";
    public static final String COMMA = ",";
    public static final String COMMA_JOINER = ", ";
    public static final String EQUALS = "=";
    public static final String CSV_SEPARATOR = ";";
    public static final String ARROW = "->";
    public static final String STRING_FORMAT = "%s";
    public static final String NUMBER_FORMAT = "%d";
    public static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";
    public static final String ONE = "1";
    // other strings
    public static final String ID = "id";
    public static final String NAME = "name";
    public static final String VIRTUAL_HUB_ALEGRO_BE_CODE = "BE_ALEGrO";
    public static final String VIRTUAL_HUB_ALEGRO_DE_CODE = "DE_ALEGrO";
    public static final String VIRTUAL_HUB_ALEGRO_BE_EIC = "22Y201903144---9";
    public static final String VIRTUAL_HUB_ALEGRO_DE_EIC = "22Y201903145---4";
    public static final String ALEGRO_BE_NODE_NAME = "BE_AL";
    public static final String ALEGRO_DE_NODE_NAME = "DE_AL";
    public static final String ALDE = "ALDE";
    public static final String ALBE = "ALBE";
    public static final String DANISH_TSO = "D1";
    public static final String UCTE_FORMAT = "UCTE";
    public static final String XIIDM_FORMAT = "XIIDM";
    public static final String DC = "DC";
    public static final String AC = "AC";
    public static final String REPORT_BASE_NAME = "i18n.reports";
    public static final String SENDER_ID = "22XCORESO------S";
    public static final String RECEIVER_ID = "17XTSO-CS------W";
    public static final String CE_REGION_ID = "10Y1001C--00030C";
    public static final String UCTE_IMPORT_CREATE_AREAS_KEY = "ucte.import.create-areas";
    public static final String TSO = "TSO";
    public static final String CE = "CE";
    public static final String TSO_LOWER_CASE = "tso";
    public static final String RESOLUTION = "PT60M";
    public static final String XML_EXTENSION = "xml";
    public static final String ZIP_EXTENSION = "zip";
    public static final String RTE_GSR_URL = "http://www.rte-france.com/gsr";
    public static final String MERGING_STEP = "merging-step";
    // Numbers
    public static final int DEFAULT_ALEGRO_THRESHOLD = 2000;
    public static final double MAX_FICTITIOUS_P = 9999.;
    public static final double MAX_FICTITIOUS_Q = 99999.;
    public static final int MERGING_DAY_START_INDEX = 18;
    public static final int MERGING_DATE_TIME_END_INDEX = 35;
    public static final BigDecimal MAX_GSK_SHARE = BigDecimal.valueOf(100);
    // Date management
    public static final ZoneOffset PARIS_WINTER_OFFSET = ZoneOffset.of("+01:00");
    public static final ZoneId UTC_ZONE_ID = ZoneId.of("UTC");
    public static final ZoneId PARIS_ZONE_ID = ZoneId.of("Europe/Paris");
    public static final DateTimeFormatter FILENAME_DATETIME_FMT = DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);
    public static final DateTimeFormatter FILENAME_DATE_FMT = DateTimeFormatter.ofPattern(DATE_FORMAT);

    //JAXB
    public static final Map<String, Object> JAXB_PROPERTIES = Map.of(
            JAXB_FORMATTED_OUTPUT, TRUE,
            JAXB_NO_NAMESPACE_SCHEMA_LOCATION,
            RESPONSE_XSD.getName(),
            JAXB_FRAGMENT, TRUE
    );

}
