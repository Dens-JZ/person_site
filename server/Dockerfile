# =====================================================================
# 多阶段构建：无需宿主机预先安装 JDK / Maven
# 构建上下文为 server/ 目录（由 deploy/docker-compose.yml 指定）
# =====================================================================

FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

# 先缓存依赖，加速后续代码修改后的重建
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /build/target/person-site-server-0.1.0.jar /app/app.jar

ENV TZ=Asia/Shanghai
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Xms128m -Xmx320m -jar /app/app.jar --spring.profiles.active=prod"]
