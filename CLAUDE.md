# Stock Portfolio Manager

한국·미국 주식의 매매, 평균단가, 환율 손익을 원화 기준으로 관리하는 웹 앱.

- 백엔드: Java 17, Spring Boot 4.1, JPA, MySQL (루트 폴더)
- 프론트엔드: React 19, Vite, Recharts, CSS Modules (`portfolio-frontend/`)
- 시세·환율: Yahoo Finance (비공식 API)

## 명령어

```bash
./gradlew test                              # 전체 테스트 (H2, 실제 DB·Yahoo 접속 없음)
./gradlew test --tests '*StockServiceTest'  # 일부만 실행
./gradlew bootRun                           # 백엔드 :8080 (실제 MySQL 접속)

cd portfolio-frontend
npm run dev                                 # 프론트 :5173
npm run lint && npm run build
```

## 주의

- **앱을 실행하면 실제 DB 스키마가 바뀔 수 있다.** 실행할 때 Flyway가 아직 적용 안 된 마이그레이션을 로컬 MySQL(`stock_manager`)에 적용한다. 동작 확인용 실행은 `SPRING_DATASOURCE_URL` 등 환경 변수로 별도 DB를 지정하거나 `docker compose up --build`를 쓴다.
- **스키마는 Flyway로 관리한다** (`src/main/resources/db/migration`). 엔티티를 고치면 `V2__설명.sql`처럼 새 마이그레이션을 함께 추가하고, 이미 적용된 파일은 고치지 않는다. 운영과 compose는 `ddl-auto=validate`라 엔티티와 스키마가 다르면 앱이 뜨지 않는다. 테스트는 Flyway를 끄고 H2에 `create-drop`으로 만들며, 마이그레이션은 CI의 Docker 확인 작업이 실제 MySQL로 검증한다.
- `src/main/resources/application.properties`는 DB 비밀번호가 있어 Git에서 제외돼 있다. 내용을 출력하거나 커밋하지 않는다. 테스트는 `src/test/resources/application.properties`를 쓴다.
- CORS는 `localhost:5173`, `5174`만 허용한다 (`SecurityConfig`). 프론트의 API 주소는 `VITE_API_URL`로 바꾼다.

## 구조

```
com.portfolio.stockmanager
├─ domain/{member,stock,trade,snapshot,dashboard,chart}/{controller,service,repository,entity,dto}
└─ global/{config,exception,scheduler,util}
```

- `stock`은 현재 보유 종목, `trade`는 매수·매도 기록, `snapshot`은 추이 차트용 하루 한 건의 총액이다.
- 보유 종목을 삭제해도 매매 기록은 남도록 `Trade`는 종목 정보를 복사해 저장한다.
- 화면의 상태와 API 호출은 대부분 `App.jsx`에 있고, 표시 형식은 `format.js`에 모은다.

## 지켜야 할 규칙

**인증**
- Spring Security는 모든 요청을 허용한다. 회원 데이터를 다루는 API는 컨트롤러에서 반드시 `LoginSession.requireMemberId(request)`를 호출한다.
- 클라이언트가 보낸 회원 id를 믿지 않고, 종목은 `findByIdAndMemberId`로 본인 것만 조회한다.

**금액 계산**
- 가격은 원화 정수(`Integer`), 수량은 `BigDecimal`(소수점 6자리)이다. 수량 비교는 `equals`가 아닌 `compareTo`로 한다.
- `.KS`, `.KQ`는 원화, 그 외 티커는 달러로 본다 (`Tickers`). 다른 통화는 지원하지 않는다.
- 실현손익 = (매도가 − 평균 매수가) × 수량 − 매도 수수료 − 세금 − 매도분의 매수 수수료. 매수 수수료는 평균단가에 넣지 않고 `Stock.buyFee`에 따로 둔다.
- `SellDialog.jsx`의 예상 손익도 같은 식이므로, 계산을 바꾸면 양쪽을 함께 고친다.

**동시성**
- 시세 갱신은 `StockRepository.updatePrice`로 시세 컬럼만 바꾼다. 엔티티를 읽어 저장하면 그사이의 매매를 덮어쓴다.
- 매매·수정·삭제는 `lockMember`로 회원 행을 잠근 뒤 처리하고, Yahoo 조회는 잠그기 전에 끝낸다.
- `snapshotService.recordQuietly`는 매매 트랜잭션이 끝난 뒤 컨트롤러에서 호출한다.

**Yahoo API**
- 한글 검색은 지원하지 않는다. 한글 종목명은 `TickerCatalog`에 있는 것만 찾을 수 있다.
- 빈 검색 결과가 CDN에 캐시될 수 있어, 재시도할 때는 URL을 다르게 한다 (`PriceService.searchByName`).

**오류 응답**
- 예상한 오류는 `ApiException`으로 던진다. 응답은 `{"message": "한글 안내"}` 형식이고 화면에 그대로 표시된다.

## 테스트

- 원래 코드와 같은 패키지 구조로 두고, 메서드 이름은 한글로 쓴다 (`보유_수량보다_많이_팔_수_없다`).
- controller는 `@WebMvcTest` + `@Import(SecurityConfig.class)`, repository는 `@DataJpaTest`, 외부 HTTP는 `MockRestServiceServer`를 쓴다.
- 공통 데이터는 `support/Fixtures`, DTO 검증은 `support/Validation`을 쓴다.
- 프론트엔드 테스트는 없다. 화면을 바꾸면 린트와 빌드를 돌리고 브라우저로 확인한다.

## 작성 방식

- 주석, 사용자 안내 문구, 커밋 메시지는 한글로 쓴다. 커밋은 `feat:`, `fix:`, `refactor:`, `test:`로 시작한다.
- 작업 브랜치를 만들지 않고 `main`에 직접 커밋하고 푸시한다. 커밋과 푸시는 요청받았을 때만 한다.
