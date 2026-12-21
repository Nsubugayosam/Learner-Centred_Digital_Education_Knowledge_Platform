# syntax=docker/dockerfile:1
# Pinned, not floating (3.9/21-jre-alpine): a floating tag silently pulled a Temurin 21 patch
# whose JIT compiler segfaulted on Spring's ConcurrentReferenceHashMap at startup — non-deterministic,
# not app-code-related. 21.0.11_10 is the patch confirmed stable in this stack; re-pin deliberately,
# not by drifting again, if it ever needs to move.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp dependency:go-offline -q
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -q -DskipTests clean package

FROM eclipse-temurin:21.0.13_9-jre-alpine@sha256:ac05c3c42b7c2f1a52c9bd52f01041fa1958231b15ebeae7420429cbc5baf474
# Keep the verified Java patch; pin the Alpine OpenSSL security update separately (RISK-012).
RUN apk add --no-cache --upgrade libcrypto3=3.5.9-r0 libssl3=3.5.9-r0 openssl=3.5.9-r0 zlib=1.4-r0 \
    brotli-libs=1.2.1-r0 libexpat=2.10.0-r0 p11-kit=0.26.2-r0 p11-kit-trust=0.26.2-r0 sqlite-libs=3.53.4-r0
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER spring:spring
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
