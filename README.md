# Stock Portfolio Manager

한국·미국 주식의 매매 기록, 평균단가, 환율 손익을 원화 기준으로 관리하는 웹 애플리케이션입니다.

![대시보드](README-images/main.png)

![매매와 보유 종목](README-images/dashboard.png)

## 주요 기능

- **매매 관리:** 매수·매도 기록, 평균단가 자동 계산, 소수점 주식, 수수료·세금을 반영한 실현손익
- **종목 조회:** 주요 종목 자동완성, 한국 종목코드와 미국 종목 이름·티커 검색
- **시세 갱신:** 현재가와 환율을 10분마다 자동 갱신, 수동 갱신 지원
- **환율 분석:** 미국 주식 손익을 주가 효과와 환율 효과로 분리
- **대시보드:** 평가손익·실현손익, 일별 수익률 추이, 종목별 비중과 손익 차트
- **회원:** 회원가입·로그인, 회원별 포트폴리오

## 기술 스택

| 구분 | 기술 |
|---|---|
| 백엔드 | Java 17, Spring Boot 4.1, Spring Data JPA, Spring Security |
| 프론트엔드 | React 19, Vite, Recharts, Axios |
| 데이터베이스 | MySQL 8 (테스트는 H2) |
| 시세·환율 | Yahoo Finance |

## 실행 방법

Java 17, Node.js, MySQL이 필요합니다.

**1. 데이터베이스 생성**

```sql
CREATE DATABASE stock_manager;
```

**2. 백엔드 설정**

`src/main/resources/application.properties` 파일을 만듭니다. 테이블은 처음 실행할 때 자동으로 생성됩니다.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/stock_manager
spring.datasource.username=사용자명
spring.datasource.password=비밀번호
spring.jpa.hibernate.ddl-auto=update
```

**3. 백엔드 실행** (http://localhost:8080)

```bash
./gradlew bootRun
```

**4. 프론트엔드 실행** (http://localhost:5173)

```bash
cd portfolio-frontend
npm install
npm run dev
```

## 테스트

MySQL 없이 실행할 수 있습니다.

```bash
./gradlew test
```

## 프로젝트 구조

```
├─ src/main/java/com/portfolio/stockmanager
│  ├─ domain      회원, 종목, 매매, 추이 기록, 대시보드, 차트
│  └─ global      설정, 예외 처리, 스케줄러, 공통 유틸
├─ src/test       도메인·계층별 테스트
└─ portfolio-frontend
   └─ src         React 화면
```
