FROM openjdk:17-jdk-slim AS build
WORKDIR /app

RUN apt-get update \
  && apt-get install -y --no-install-recommends maven \
  && rm -rf /var/lib/apt/lists/*

COPY pom.xml .
COPY src ./src

RUN mvn -q -DskipTests package

FROM openjdk:17-jdk-slim
WORKDIR /app

COPY --from=build /app/target/quota-manager-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]

