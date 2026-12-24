FROM eclipse-temurin:22-jdk AS build
WORKDIR /build

COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties gradle.lockfile ./
COPY gradle ./gradle
COPY buildSrc ./buildSrc
COPY analytics ./analytics
COPY common ./common
COPY core ./core
COPY economy ./economy
COPY server-tests ./server-tests
COPY faction ./faction
COPY hub ./hub
COPY survival ./survival
COPY items ./items
COPY nest ./nest
COPY notebook ./notebook
COPY progression ./progression
COPY trade ./trade
COPY world ./world
COPY src ./src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon assemble

RUN mkdir -p /out/Fireland \
    && cp build/libs/Fireland-*.jar /out/Fireland.jar \
    && sed -e '/^databases:/,/^[a-z]/{' \
           -e 's/^\(    host:\).*/\1 "mariadb"/' \
           -e 's/^\(    user:\).*/\1 "root"/' \
           -e 's/^\(    pass:\).*/\1 "pass"/' \
           -e 's/^\(    name:\).*/\1 "fireland"/' \
           -e 's/^\(    port:\).*/\1 3306/' \
           -e '}' src/main/resources/config.yml > /out/Fireland/config.yml

FROM itzg/minecraft-server:java25

ENV TYPE=PAPER \
    VERSION=1.21.10 \
    MEMORY=4G

COPY --from=build /out/Fireland.jar /plugins/Fireland.jar
COPY --from=build /out/Fireland/config.yml /plugins/Fireland/config.yml
