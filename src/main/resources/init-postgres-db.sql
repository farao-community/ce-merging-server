/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */

DROP TABLE IF EXISTS logging_event_exception;
DROP TABLE IF EXISTS logging_event_property;
DROP TABLE IF EXISTS logging_event;

CREATE TABLE logging_event
(
    timestmp          BIGINT       NOT NULL,
    formatted_message TEXT         NOT NULL,
    logger_name       VARCHAR(256) NOT NULL,
    level_string      VARCHAR(256) NOT NULL,
    thread_name       VARCHAR(256),
    reference_flag    SMALLINT,
    arg0              VARCHAR(256),
    arg1              VARCHAR(256),
    arg2              VARCHAR(256),
    arg3              VARCHAR(256),
    caller_filename   VARCHAR(256),
    caller_class      VARCHAR(256),
    caller_method     VARCHAR(256),
    caller_line       CHAR(4),
    event_id          BIGINT UNIQUE GENERATED ALWAYS AS IDENTITY
);

CREATE TABLE logging_event_property
(
    event_id     BIGINT,
    mapped_key   VARCHAR(254) NOT NULL,
    mapped_value TEXT,
    PRIMARY KEY (event_id, mapped_key),
    FOREIGN KEY (event_id) REFERENCES logging_event (event_id)
);

CREATE TABLE logging_event_exception
(
    event_id   BIGINT       NOT NULL,
    i          SMALLINT     NOT NULL,
    trace_line VARCHAR(256) NOT NULL,
    PRIMARY KEY (event_id, i),
    FOREIGN KEY (event_id) REFERENCES logging_event (event_id)
);
