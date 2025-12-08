# syntax=docker/dockerfile:1.4
FROM maven:3.9-eclipse-temurin-17

WORKDIR /workspace

# Optimize Maven settings: disable update checks, use parallel downloads, enable aggressive caching
RUN mkdir -p /opt/maven/.m2 && \
    cat > /opt/maven/.m2/settings.xml <<'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.2.0 http://maven.apache.org/xsd/settings-1.2.0.xsd">
  <localRepository>/opt/maven/.m2/repository</localRepository>
  <interactiveMode>false</interactiveMode>
  <offline>false</offline>
  <pluginGroups/>
  <servers/>
  <mirrors>
    <mirror>
      <id>central</id>
      <mirrorOf>*</mirrorOf>
      <url>https://repo.maven.apache.org/maven2</url>
    </mirror>
  </mirrors>
  <profiles>
    <profile>
      <id>fast</id>
      <properties>
        <maven.compiler.useIncrementalCompilation>false</maven.compiler.useIncrementalCompilation>
        <maven.artifact.threads>20</maven.artifact.threads>
        <maven.wagon.http.retryHandler.count>3</maven.wagon.http.retryHandler.count>
        <maven.wagon.httpconnectionManager.ttlSeconds>120</maven.wagon.httpconnectionManager.ttlSeconds>
      </properties>
    </profile>
  </profiles>
  <activeProfiles>
    <activeProfile>fast</activeProfile>
  </activeProfiles>
</settings>
EOF

# Ensure Maven cache directory exists and is writable by Jenkins user (uid 1000)
RUN mkdir -p /opt/maven/.m2/repository && chmod -R 777 /opt/maven

# Leverage dependency caching: copy pom.xml first for better Docker layer caching
COPY pom.xml .

# Download all dependencies once and cache in image layer
# Use --mount=type=cache for BuildKit to cache Maven dependencies between builds
RUN --mount=type=cache,target=/opt/maven/.m2/repository,sharing=locked \
    mvn -B -nsu -T 1C dependency:go-offline dependency:resolve-sources || true

# Copy source code and configs (these change more frequently)
COPY src ./src
COPY docker ./docker
COPY testng.xml ./testng.xml

# Optimized JVM and Maven settings for faster builds
ENV JAVA_OPTS="-Xmx1536m -XX:+UseG1GC -XX:+UseStringDeduplication -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200"
ENV MAVEN_OPTS="-Xmx1536m -Dmaven.artifact.threads=20 -Dmaven.wagon.http.retryHandler.count=3 -Dmaven.wagon.httpconnectionManager.ttlSeconds=120"
ENV MAVEN_CONFIG="/opt/maven/.m2"
# Enable Maven parallel builds
ENV MAVEN_ARGS="-T 1C"

# Removed ENTRYPOINT to allow Jenkins to run commands in container
# Jenkins Docker Pipeline plugin needs to execute commands directly

