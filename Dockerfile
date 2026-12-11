# Fireland - image de test
#
# Etape 1 : compilation du plugin (Java 22, comme dans le pom)
# Etape 2 : serveur Paper 1.21.10 sur Java 25 avec le plugin installé
#
# Prérequis : libs/PhatLoots.jar doit être présent (il n'est pas versionné).

FROM maven:3.9-eclipse-temurin-22 AS build
WORKDIR /build

# Dépendances d'abord, pour profiter du cache Docker
COPY pom.xml .
COPY config ./config
COPY libs ./libs
# paper-nms doit générer son jar mappé avant la première compilation
RUN mvn -B ca.bkaw:paper-nms-maven-plugin:1.4.10:init

COPY src ./src
# "package" et pas "install" : la phase install envoie le jar en SFTP sur le serveur de prod
RUN mvn -B package

# Configuration par défaut du plugin, branchée sur la base de données du docker-compose
RUN mkdir -p /out/Fireland \
    && cp target/Fireland-*.jar /out/Fireland.jar \
    && sed -e '/^databases:/,/^[a-z]/{' \
           -e 's/^\(    type:\).*/\1 "MySQL"/' \
           -e 's/^\(    host:\).*/\1 "db"/' \
           -e 's/^\(    user:\).*/\1 "fireland"/' \
           -e 's/^\(    pass:\).*/\1 "fireland"/' \
           -e 's/^\(    name:\).*/\1 "fireland"/' \
           -e 's/^\(    port:\).*/\1 3306/' \
           -e '}' src/main/resources/config.yml > /out/Fireland/config.yml


FROM itzg/minecraft-server:java25

ENV TYPE=PAPER \
    VERSION=1.21.10 \
    MEMORY=4G

# /plugins est copié dans /data/plugins au démarrage du conteneur
COPY --from=build /out/Fireland.jar /plugins/Fireland.jar
COPY --from=build /out/Fireland/config.yml /plugins/Fireland/config.yml
