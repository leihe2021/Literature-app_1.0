# Literature Assistant

科研文献管理应用，基于 Spring Boot 3 + Vue 3 的全栈应用，集成 AI 为用户提供智能文献阅读指南生成和分类功能。

## 功能特性

- **文献管理**: 支持 PDF、DOC、DOCX、MD 等格式文件上传与管理
- **AI 阅读指南**: 基于 MiniMax API 智能生成文献阅读指南
- **在线预览**: PDF 文件可直接在浏览器中在线阅读
- **标签分类**: 支持为文献添加标签进行分类管理
- **状态跟踪**: 跟踪文献处理状态（待处理/已完成/失败）
- **流式响应**: SSE 流式返回 AI 生成过程

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.3.0 + Java 21 |
| 前端 | Vue 3 + Vite 4.5.0 + Element Plus |
| 数据库 | H2 嵌入式数据库 |
| AI | MiniMax API (SSE 流式响应) |
| ORM | MyBatis-Plus 3.5.5 |

## 项目结构

```
literature_app/
├── src/main/java/com/yuyuan/literature/     # 后端代码
│   ├── controller/                           # REST 控制器
│   ├── service/                              # 业务逻辑
│   ├── mapper/                              # MyBatis Mapper
│   ├── entity/                              # 实体类
│   ├── dto/                                 # 数据传输对象
│   ├── config/                               # 配置类
│   └── common/                              # 通用类（异常处理、响应封装）
├── src/main/resources/
│   ├── application.yml                      # 应用配置
│   ├── mapper/*.xml                         # MyBatis XML
│   └── schema.sql                           # H2 数据库 Schema
├── literature-assistant-frontend/           # 前端代码
│   ├── src/
│   │   ├── components/                       # Vue 组件
│   │   ├── views/                           # 页面视图
│   │   ├── stores/                          # Pinia 状态管理
│   │   └── router/                          # Vue Router 配置
│   └── package.json
├── pom.xml                                  # Maven 配置
├── package.json                             # 前端依赖配置
└── README.md
```

## 环境要求

- **Java**: 21 或更高版本
- **Node.js**: 18 或更高版本
- **Maven**: 3.6 或更高版本

## 安装与运行

### 方式一：一键启动（推荐）

#### Windows 用户

一键启动前需要先运行一次 `npm install` 安装前端依赖。

1. **启动后端**：双击运行 `start.bat`，或右键选择"使用 PowerShell 运行"
2. **启动前端**：双击运行 `start_frontend.bat`

> 注意：需要先安装依赖（见下方"方式二"的第一步）

#### Linux/macOS 用户
```bash
# 添加执行权限
chmod +x start.sh

# 启动后端
./start.sh
```

> 前端需要在另一个终端运行：`cd literature-assistant-frontend && npm install && npm run dev`

### 方式二：手动启动

#### 第一步：安装前端依赖

```bash
# 进入前端目录
cd literature-assistant-frontend

# 安装依赖（仅首次运行需要）
npm install
```

#### 第二步：启动后端

```bash
# 进入项目根目录
cd literature_app

# 编译并启动后端（Windows）
.\mvnw.cmd spring-boot:run

# 编译并启动后端（Linux/macOS）
./mvnw.sh spring-boot:run
```

后端启动后运行在 `http://localhost:8086`

#### 第三步：启动前端

```bash
# 新开一个终端，进入前端目录
cd literature-assistant-frontend

# 启动开发服务器
npm run dev
```

前端启动后运行在 `http://localhost:3000`

### 第四步：访问应用

打开浏览器访问 `http://localhost:3000`

## 服务地址一览

| 服务 | 地址 |
|------|------|
| 前端应用 | http://localhost:3000 |
| 后端 API | http://localhost:8086/api |
| API 文档 (Knife4j) | http://localhost:8086/api/doc.html |
| H2 数据库控制台 | http://localhost:8086/api/h2-console |

> **注意**: 首次访问 H2 控制台时，使用以下凭据：
> - JDBC URL: `jdbc:h2:./data/literature_assistant`
> - 用户名: `sa`
> - 密码: （为空）

## 配置说明

### AI API Key 配置

1. 获取 MiniMax API Key
2. 编辑 `src/main/resources/application.yml`，找到 `literature.ai` 部分：

```yaml
literature:
  ai:
    api-key: your-api-key-here
    model: MiniMax-M2.7    # 可选，默认 MiniMax-M2.7
    max-tokens: 8000       # 可选，默认 8000
```

### 端口配置

如果需要修改端口，编辑 `src/main/resources/application.yml`：

```yaml
server:
  port: 8086    # 后端端口

# 前端端口在 literature-assistant-frontend/vite.config.js 中修改
```

## 常见问题

### 1. 端口被占用

```bash
# Windows 查找占用端口的进程
netstat -ano | findstr :8086

# 结束进程
taskkill /F /PID <PID>
```

### 2. 数据库错误

如遇到数据库错误，停止应用后删除以下文件后重新启动：
- `data/literature_assistant.mv.db`
- `data/literature_assistant.trace.db`

应用会自动重建数据库。

### 3. 前端无法连接后端

确保后端已启动且运行在 `http://localhost:8086`，前端代理配置会自动转发 `/api` 请求到后端。

### 4. 编译错误

```bash
# 清理并重新编译
.\mvnw.cmd clean compile
```

## 生产环境部署

### 后端打包

```bash
.\mvnw.cmd clean package -DskipTests
```

打包后的 JAR 文件位于 `target/literature-app-0.0.1-SNAPSHOT.jar`

### 前端打包

```bash
cd literature-assistant-frontend
npm run build
```

打包后的文件位于 `literature-assistant-frontend/dist/`

## API 接口文档

启动后端后，访问 http://localhost:8086/api/doc.html 查看完整的 API 文档。

### 主要接口

| 方法 | 接口 | 说明 |
|------|------|------|
| GET | /api/literature/page | 分页查询文献 |
| POST | /api/literature/upload | 上传文献 |
| GET | /api/literature/{id} | 获取文献详情 |
| POST | /api/literature/remove/{id} | 删除文献 |
| PUT | /api/literature/{id}/tags | 更新文献标签 |
| GET | /api/literature/download/{id} | 下载原始文件 |
| GET | /api/literature/guide/{id} | 生成阅读指南 (SSE 流式) |
| GET | /api/literature/guide/download/{id} | 下载阅读指南 |
| GET | /api/literature/status/counts | 获取各状态文献数量 |

## 开发指南

### 添加新文件类型支持

1. 在 `application.yml` 的 `allowed-extensions` 中添加扩展名
2. 在 `FileProcessingService.java` 中添加对应的解析方法

### 扩展查询条件

1. 在 `LiteratureQueryRequest` 中添加新的查询字段
2. 在 `LiteratureMapper.xml` 和 `LiteratureServiceImpl` 中添加对应的查询逻辑

### 修改页面

前端页面位于 `literature-assistant-frontend/src/views/` 目录：
- `LiteratureListView.vue` - 文献列表页
- `LiteratureDetailView.vue` - 文献详情页

组件位于 `literature-assistant-frontend/src/components/` 目录。

## 许可证

本项目仅供学习研究使用。