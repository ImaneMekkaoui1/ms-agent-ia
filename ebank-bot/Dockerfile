FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN mkdir /data && chown 10001:10001 /data
COPY target/ebank-bot-*.jar /app/service.jar
USER 10001:10001
EXPOSE 8058
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
