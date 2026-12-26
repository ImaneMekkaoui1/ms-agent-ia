FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN mkdir /data && chown 10001:10001 /data
COPY target/discovery-service-*.jar /app/service.jar
USER 10001:10001
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
