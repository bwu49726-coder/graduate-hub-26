CREATE TABLE IF NOT EXISTS accounts (
 login varchar(64) primary key, display_name varchar(64) not null, role varchar(12) not null,
 passhash varchar(100) not null, department varchar(100) not null default '', active boolean not null default true
);
CREATE TABLE IF NOT EXISTS records (
 id bigint primary key auto_increment, kind varchar(64) not null, owner varchar(64) not null,
 content json not null, state varchar(24) not null, steps json not null, stage int not null default 0,
 version int not null default 0, removed boolean not null default false,
 created datetime default current_timestamp, updated datetime default current_timestamp on update current_timestamp,
 index by_kind(kind,removed), index by_owner(owner,kind)
);
CREATE TABLE IF NOT EXISTS events (
 id bigint primary key auto_increment, rid bigint not null, actor varchar(64) not null, action varchar(100) not null,
 note text not null, happened datetime default current_timestamp, index by_record(rid)
);
CREATE TABLE IF NOT EXISTS attachments (
 id char(36) primary key, uploader varchar(64) not null, filename varchar(255) not null, bytes longblob not null,
 created datetime default current_timestamp
);
CREATE TABLE IF NOT EXISTS messages (
 id bigint primary key auto_increment, recipient varchar(64) not null, rid bigint, title varchar(255) not null,
 seen boolean default false, created datetime default current_timestamp, index by_recipient(recipient)
);
CREATE TABLE IF NOT EXISTS counters (prefix varchar(128) primary key, n int not null);
