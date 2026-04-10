create table flow_definition (
    id bigint primary key auto_increment,
    code varchar(128) not null unique,
    name varchar(255) not null,
    description varchar(1000),
    source_type varchar(64) not null,
    status varchar(32) not null,
    runtime_state varchar(32) not null,
    current_published_version_id bigint,
    created_at datetime not null,
    updated_at datetime not null
);

create table flow_draft (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null unique,
    definition_json json not null,
    checksum varchar(64) not null,
    updated_at datetime not null
);

create table flow_version (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null,
    version integer not null,
    state varchar(32) not null,
    definition_json json not null,
    checksum varchar(64) not null,
    created_at datetime not null,
    published_at datetime,
    constraint uq_flow_version unique (flow_definition_id, version)
);

create table flow_runtime_record (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null unique,
    active_version_id bigint,
    registration_id varchar(128),
    runtime_state varchar(32) not null,
    last_operation varchar(32) not null,
    last_error varchar(2000),
    started_at datetime,
    updated_at datetime not null
);
