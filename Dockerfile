FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
RUN mvn -B -ntp -DskipTests package && \
    mkdir /apps && \
    for module in configuration discovery gateway customer-command customer-query inventory-command inventory-query order-command order-query analytics; do \
      cp "$module"/target/"$module"-1.0.0.jar "/apps/$module.jar"; \
    done

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && \
    useradd --system --create-home app && mkdir /streams && chown app:app /streams
COPY --from=build /apps /apps
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=55", "-jar"]
