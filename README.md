<p align="center">
  <h1 align="center">🔒 IndustrialAgent — Harness层（Engine）</h1>
  <p align="center">
    <strong>工业级流程执行引擎 + 多协议设备管理</strong><br/>
    <em>Spring Boot 3.2 · Java 17 · 6种工业协议 · 15种流程节点</em>
  </p>
  <p align="center">
    <img src="https://img.shields.io/badge/Java-17-orange" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.2-green" />
    <img src="https://img.shields.io/badge/License-Apache%202.0-blue" />
  </p>
</p>

---

## 模块

| 模块 | 功能 |
|------|------|
| `common` | 公共工具类、常量、配置 |
| `device` | 设备管理 + 6种协议Handler |
| `flow` | 流程引擎（节点注册、执行编排、上下文管理） |
| `variable` | 变量系统（全局变量、设备变量、变量树） |
| `ui` | UI后端（页面渲染、组件绑定） |
| `runner` | 流程执行器 |
| `plc-simulator` | 内部测试用PLC仿真器 |

## 协议支持

| 协议 | Handler | 读 | 写 |
|------|---------|:--:|:--:|
| Modbus TCP | `ModbusTcpHandler` | ✅ | ✅ |
| Modbus RTU | `ModbusRtuHandler` | ✅ | ✅ |
| MQTT | `MqttHandler` | ✅ | ✅ |
| TCP Socket | `TcpHandler` | ✅ | ✅ |
| HTTP REST | `HttpHandler` | ✅ | ✅ |
| TTL Serial | `TtlHandler` | ✅ | ✅ |

## 快速开始

```bash
# 编译
mvn clean install

# 启动执行器
cd runner && mvn spring-boot:run
```

## 相关仓库

| 仓库 | 说明 |
|------|------|
| [industrial-agent](../industrial-agent) | 总仓库 |
| [industrial-agent-agent](../industrial-agent-agent) | Agent层（LLM生成引擎） |
| [industrial-agent-studio](../industrial-agent-studio) | 交互层（前端可视化） |

## License

Apache License 2.0
