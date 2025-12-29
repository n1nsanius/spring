FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

COPY .mvn .mvn
COPY mvnw .
COPY pom.xml .
COPY src src

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

ARG MAVEN_PROFILE=ddl

RUN ./mvnw clean install -Pddl -DskipTests

FROM eclipse-temurin:17-jdk
WORKDIR /app

COPY --from=build /app/target/*.jar /app/spring-boot-app.jar

EXPOSE 8080

ENV profile=ddl

CMD ["sh", "-c", "java -jar spring-boot-app.jar --spring.profiles.active=${profile}"]