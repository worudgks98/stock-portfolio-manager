-- 첫 스키마. 엔티티 기준으로 Hibernate가 만드는 MySQL DDL과 같다.
-- 이미 적용된 마이그레이션 파일은 고치지 않는다. 스키마를 바꿀 때는 V2__설명.sql처럼 새 파일을 추가한다.

create table member (
    id       bigint       not null auto_increment,
    email    varchar(255) not null,
    name     varchar(255) not null,
    password varchar(255) not null,
    primary key (id),
    constraint uk_member_email unique (email)
) engine=InnoDB;

-- 보유 종목
create table stock (
    id                bigint not null auto_increment,
    member_id         bigint,
    stock_name        varchar(255),
    ticker            varchar(255),
    quantity          decimal(19,6),
    buy_price         integer,
    buy_fee           bigint,
    buy_exchange_rate float(53),
    current_price     integer,
    current_price_usd float(53),
    exchange_rate     float(53),
    price_updated_at  datetime(6),
    primary key (id),
    constraint fk_stock_member foreign key (member_id) references member (id)
) engine=InnoDB;

-- 매수·매도 기록. 종목을 삭제해도 남도록 종목 정보를 복사해 저장한다.
create table trade (
    id              bigint         not null auto_increment,
    member_id       bigint         not null,
    stock_name      varchar(255),
    ticker          varchar(255),
    type            enum ('BUY','SELL') not null,
    quantity        decimal(19,6)  not null,
    price           integer        not null,
    price_usd       float(53),
    exchange_rate   float(53),
    fee             bigint,
    tax             bigint,
    realized_profit bigint,
    traded_at       datetime(6)    not null,
    primary key (id),
    constraint fk_trade_member foreign key (member_id) references member (id)
) engine=InnoDB;

create index idx_trade_member on trade (member_id, traded_at);

-- 추이 차트용 하루 한 건의 총액
create table portfolio_snapshot (
    id               bigint not null auto_increment,
    member_id        bigint not null,
    snapshot_date    date   not null,
    total_investment bigint not null,
    total_value      bigint not null,
    primary key (id),
    constraint uk_snapshot_member_date unique (member_id, snapshot_date),
    constraint fk_snapshot_member foreign key (member_id) references member (id)
) engine=InnoDB;
