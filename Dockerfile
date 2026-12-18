# 백엔드(Spring Boot) 이미지.
# 1단계에서 JDK로 jar를 만들고, 2단계에는 실행에 필요한 JRE와 jar만 담아 이미지를 작게 유지한다.

# ---------- 1단계: 빌드 ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace

# Maven Central이 429(요청 과다)를 보낼 때를 대비해 의존성 다운로드 재시도를 늘린다
ENV GRADLE_OPTS="-Dorg.gradle.internal.repository.max.retries=8 -Dorg.gradle.internal.repository.initial.backoff=2000"

# 빌드 설정만 먼저 복사해 의존성을 받아 둔다.
# 소스만 바뀌었을 때는 이 층을 캐시에서 재사용해 빌드가 빨라진다.
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN ./gradlew dependencies --no-daemon > /dev/null

COPY src src
# 테스트는 CI의 백엔드 테스트 작업에서 따로 돌린다
RUN ./gradlew bootJar --no-daemon -x test \
 && cp "$(ls build/libs/*.jar | grep -v plain)" app.jar

# ---------- 2단계: 실행 ----------
FROM eclipse-temurin:17-jre

# 코드 일부가 시간대 없이 LocalDateTime.now()를 쓰므로 로컬과 같은 한국 시간으로 맞춘다
ENV TZ=Asia/Seoul

# root가 아닌 전용 사용자로 실행한다
RUN groupadd --system app && useradd --system --gid app app
USER app
WORKDIR /app

COPY --from=build /workspace/app.jar app.jar

EXPOSE 8080

# DB 접속 정보는 이미지에 넣지 않고 실행할 때 환경 변수로 받는다.
#   SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD
# 컨테이너 메모리 한도의 75%까지 힙으로 쓴다
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Duser.timezone=Asia/Seoul", "-jar", "app.jar"]
