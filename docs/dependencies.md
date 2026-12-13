# Dependencies

Every version is in [libs.versions.toml](../gradle/libs.versions.toml). The `Dependencies` workflow checks them on every pull
request, and every Monday once the workflow is on the default branch.

| Check | What it covers | Result |
|---|---|---|
| Vulnerabilities | Every library inside the jar, compared with the [OSV](https://osv.dev) database | Fails if one is known |
| Updates | Every library and tool | Writes a report in the summary of the run, never fails |

An update does not fail the build, because a new release elsewhere should not block an unrelated pull request.

Paper and the other plugins are not in the jar. Their version must follow the one installed on the server, so an update in the
report is not always one to apply.

## Change a library

`gradle.lockfile` lists the exact content of the jar, including the libraries that come with another one. After a change in
`libs.versions.toml`, write it again and commit it. The build fails if it is out of date.

```sh
./gradlew dependencies --configuration runtimeClasspath --write-locks
```

## Run the checks

```sh
./gradlew dependencyUpdates --no-parallel
docker run --rm -v .:/src ghcr.io/google/osv-scanner:v2.7.1 scan source -L /src/gradle.lockfile
```
