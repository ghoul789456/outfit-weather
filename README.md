# outfit-weather

天气穿搭推荐服务端，使用 Java 25、Spring Boot 4.2.0 和 Maven。

当前已配置 Spring Web MVC、Actuator 健康检查和应用上下文测试，可在此基础上开发业务接口。

## 环境要求

- JDK 25。
- 首次构建需联网下载 Maven 和依赖。仓库已包含 Maven Wrapper，无需单独安装 Maven。

macOS 安装多个 JDK 时，可在当前终端切换至 Java 25：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

## 在 IDEA 中打开

1. 使用 IDEA 打开项目根目录的 `pom.xml`，选择作为项目打开；如果已经打开本仓库，可右键 `pom.xml`，选择 **Add as Maven Project**。
2. 将 **Project SDK** 和 **Maven Runner JRE** 设置为 JDK 25，等待 Maven 同步完成。
3. 运行 `com.example.outfitweather.OutfitWeatherApplication` 的 `main()` 方法。

## 启动与验证

macOS / Linux：

```bash
./mvnw spring-boot:run
```

Windows：

```powershell
.\mvnw.cmd spring-boot:run
```

默认端口为 `8080`，可通过环境变量 `PORT` 修改。启动后检查：

```bash
curl http://localhost:8080/actuator/health
```

正常返回：

```json
{"groups":["liveness","readiness"],"status":"UP"}
```

业务接口尚未添加，访问根路径 `/` 返回 404 属于正常情况。

## 测试与打包

```bash
./mvnw clean verify
java -jar target/outfit-weather-0.0.1-SNAPSHOT.jar
```

## 目录结构

```text
src/main/java/com/example/outfitweather/  启动类与业务代码
src/main/resources/                     应用配置与资源
src/test/java/com/example/outfitweather/ 测试代码
```
