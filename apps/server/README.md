# Xiaoyi Gen2 Server (Micronaut)

## 初始化项目

由于 Gradle Wrapper 的 jar 文件没有包含在内，需要先初始化 Gradle：

```bash
cd apps/server

# 如果安装了 Gradle
gradle wrapper --gradle-version 9.2.1

# 或者使用 Gradle 直接构建
gradle build
```

## 技术栈

- Java 21
- Micronaut 4.10.6
- Gradle 9.2.1
- PostgreSQL
- Hibernate JPA
- Lombok

## 项目结构

```
apps/server/
├── src/
│   ├── main/
│   │   ├── java/com/xiaoyi/
│   │   └── resources/
│   └── test/
├── build.gradle
├── gradle.properties
├── settings.gradle
└── package.json
```

## 快速开始

### 1. 初始化 Gradle Wrapper

```bash
cd apps/server
gradle wrapper --gradle-version 9.2.1
```

### 2. 运行开发服务器

```bash
./gradlew run
```

### 3. 构建项目

```bash
./gradlew build
```

### 4. 运行测试

```bash
./gradlew test
```

## Turborepo 集成

项目已集成到 Turborepo monorepo，可以在根目录使用以下命令：

```bash
# 从 monorepo 根目录
pnpm turbo run build --filter=@xiaoyi/server
pnpm turbo run dev --filter=@xiaoyi/server
pnpm turbo run test --filter=@xiaoyi/server
```

## 配置

- `application.yml` - 主配置文件
- `gradle.properties` - Gradle 和 Micronaut 版本配置

## 依赖管理

所有依赖版本在参考项目 `/home/hyl/repository/contra_crm/worktree/main/services/api` 的基础上保持一致：

- Micronaut: 4.10.6
- Lombok: 1.18.42
- JUnit Jupiter: 5.x
- Mockito: 5.21.0
- PostgreSQL Driver: 最新版本
- Reactor: 3.8.1
- ULID Creator: 5.2.3
