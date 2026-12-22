FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace
RUN apt-get update && apt-get upgrade -y && rm -rf /var/lib/apt/lists/*

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw --batch-mode --no-transfer-progress -DskipTests package

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
RUN apt-get update && apt-get upgrade -y && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/target/finsight-0.0.1-SNAPSHOT.jar /app/finsight.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/finsight.jar"]