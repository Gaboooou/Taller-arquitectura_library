# Stage 1: build the application distribution with JDK 21 and the Gradle wrapper
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle/wrapper ./gradle/wrapper
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
# Fill the Gradle, protoc, and gRPC plugin caches with a minimal stub source set so changes in src/ reuse this layer
RUN mkdir -p src/main/proto src/main/java/cl/ucn/disc/arqsist/library && printf 'syntax = "proto3";\nservice S { rpc P (M) returns (M); }\nmessage M {}\n' > src/main/proto/stub.proto && printf 'package cl.ucn.disc.arqsist.library;\npublic class App { public static void main(String[] a) {} }\n' > src/main/java/cl/ucn/disc/arqsist/library/App.java && ./gradlew build -x test --no-daemon && rm -rf src build
COPY src ./src
RUN ./gradlew installDist -x test --no-daemon

# Stage 2: run the packaged distribution on a minimal JRE 21 image as a non-root user
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN groupadd --system library && useradd --system --gid library --create-home --shell /usr/sbin/nologin library && mkdir -p /data && chown -R library:library /data /app
COPY --from=build --chown=library:library /workspace/build/install/library /app
RUN chmod +x /app/bin/library
ENV DB_PATH=/data/database.db
ENV GRPC_BIND_HOST=0.0.0.0
EXPOSE 7070 50051
USER library
CMD ["/app/bin/library"]