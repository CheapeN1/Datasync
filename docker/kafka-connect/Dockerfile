FROM confluentinc/cp-kafka-connect:7.5.0

USER root

# Debezium PostgreSQL 2.4.0.Final — Maven Central (güvenilir, her ağda çalışır)
RUN curl -fSL \
    "https://repo1.maven.org/maven2/io/debezium/debezium-connector-postgres/2.4.0.Final/debezium-connector-postgres-2.4.0.Final-plugin.tar.gz" \
    | tar -xz -C /usr/share/java/

# Elasticsearch Sink Connector burada kurulmaz.
# transformation-service, Spring Data Elasticsearch ile ES'e doğrudan yazar.

RUN mkdir -p /connectors

USER appuser
