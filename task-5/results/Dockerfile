FROM gradle:8.10.2-jdk17 AS build

WORKDIR /workspace

COPY --chown=gradle:gradle . .

RUN gradle clean bootJar --no-daemon

FROM eclipse-temurin:17-jre

WORKDIR /app

RUN mkdir -p /opt/jmx /logs

ADD https://repo1.maven.org/maven2/io/prometheus/jmx/jmx_prometheus_javaagent/0.20.0/jmx_prometheus_javaagent-0.20.0.jar /opt/jmx/jmx_prometheus_javaagent.jar

COPY monitoring/jmx/jmx-config.yaml /opt/jmx/jmx-config.yaml
COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 8081
EXPOSE 9404

ENTRYPOINT ["java", "-jar", "/app/app.jar"]