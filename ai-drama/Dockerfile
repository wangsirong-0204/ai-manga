# 多阶段构建
# 阶段1: 使用 Maven 编译打包
FROM maven:3.9-eclipse-temurin-8 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# 阶段2: 使用 JRE 运行
FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=builder /build/target/ai-drama-server-1.0.0.jar app.jar

# 上传目录
VOLUME /app/uploads

EXPOSE 3002

CMD ["java", "-jar", "app.jar"]
