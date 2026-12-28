FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /src
COPY app/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY app/src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S portal && adduser -S -G portal -h /srv/saltmere portal
WORKDIR /srv/saltmere
COPY --chown=portal:portal content ./content
COPY --from=build /src/target/portal.jar ./portal.jar
USER portal
EXPOSE 8080
CMD ["java", "-Xms96m", "-Xmx288m", "-XX:+UseSerialGC", "-XX:MaxMetaspaceSize=160m", "-jar", "portal.jar"]
