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

访问根路径 `/` 返回 404 属于正常情况。

## 全天逐小时气温

```http
GET /api/weather/hourly?latitude=31.2304&longitude=121.4737
```

传入地点的纬度（-90～90）和经度（-180～180）。后端调用 Open-Meteo，按地点当地时区获取今天 00:00～23:00 的 24 个逐小时气温点，单位为摄氏度。数据是天气模型预报，已过去的时刻也会保留。

响应示例（仅截取前两个时间点，实际包含 24 项）：

```json
{
  "date": "2026-12-08",
  "timezone": "Asia/Shanghai",
  "temperatureUnit": "°C",
  "hourly": [
    { "time": "2026-12-08T00:00", "temperature": 10.5 },
    { "time": "2026-12-08T01:00", "temperature": 10.2 }
  ]
}
```

`time` 已经是地点当地时间，不带时区偏移。前端显示小时标签可直接截取字符串，避免用设备所在时区再次转换。气温缺测时为 `null`，应显示曲线断点，不要补成 0℃。

```js
const response = await fetch(
  `${API_BASE_URL}/api/weather/hourly?latitude=${latitude}&longitude=${longitude}`
);
if (!response.ok) throw new Error("获取逐小时天气失败");
const data = await response.json();
const points = data.hourly.map(item => ({
  hour: Number(item.time.slice(11, 13)),
  temperature: item.temperature,
}));
// 可用全部点画曲线，仅在 8、10、12、14、18、22 时显示标签。
```

非法或缺少坐标返回 HTTP 400；上游请求失败、超时或返回不完整数据时返回 HTTP 502。现有 `/api/weather` 的返回格式保持不变。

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
