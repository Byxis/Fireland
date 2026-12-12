FROM maven:3.9-eclipse-temurin-22 AS build
WORKDIR /build

COPY pom.xml .
COPY config ./config
COPY libs ./libs
RUN mvn -B ca.bkaw:paper-nms-maven-plugin:1.4.10:init

COPY src ./src
RUN mvn -B package

RUN mkdir -p /out/Fireland \
    && cp target/Fireland-*.jar /out/Fireland.jar \
    && sed -e '/^databases:/,/^[a-z]/{' \
           -e 's/^\(    type:\).*/\1 "MySQL"/' \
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
