# Tester Fireland avec Docker

Le `Dockerfile` compile le plugin (Java 22) puis lance un serveur Paper 1.21.10 sur Java 25.
`docker-compose.yml` garde MariaDB et phpMyAdmin, et ajoute le service `server`. La base `fireland` est créée au premier démarrage d'un volume vide (sinon la créer dans phpMyAdmin).

## Avant le premier lancement

1. Copier `PhatLoots.jar` dans `libs/` (nécessaire à la compilation).
2. Copier les plugins dont Fireland dépend dans `docker/plugins/` :
   Vault, ProtocolLib, WorldEdit, WorldGuard, WGRegionEvents (et PhatLoots pour suivre les coffres).
3. Créer un fichier `.env` à la racine avec `EULA=TRUE` pour accepter l'EULA de Minecraft.

## Lancer

```sh
docker compose up --build
```

- Serveur : `localhost:25565`
- Base de données : `localhost:3306` (root / pass), phpMyAdmin sur `localhost:8080`
- Console du serveur : `docker compose attach server` (Ctrl+P puis Ctrl+Q pour sortir)

Les heatmaps générées par `/stats` sont dans `/data/plugins/Fireland/` du conteneur :

```sh
docker compose cp server:/data/plugins/Fireland/ ./stats-output/
```

## Repartir de zéro

```sh
docker compose down -v
```
