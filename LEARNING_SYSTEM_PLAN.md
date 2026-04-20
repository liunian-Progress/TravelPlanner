# 基于Travel-Planner的个性化学习多智能体系统改造方案

## 一、项目背景

### 1.1 现有项目架构
当前项目 `travel-planner` 是一个基于Spring Boot + Spring AI的旅行规划助手，具备：
- **多智能体框架**：BaseAgent抽象类、PlnnerManus全能助手、ToolCallAgent工具调用代理
- **工具注册机制**：ToolRegistration集中管理各类工具
- **RAG检索增强**：支持向量数据库检索
- **前后端分离**：Vue 3前端 + Spring AI后端

### 1.2 赛题要求
第十五届中国软件杯大赛A组赛题 - **基于大模型的个性化资源生成与学习多智能体系统开发**，核心要求：
1. 对话式学习画像自主构建（6+维度）
2. 多智能体协同的资源生成（5种以上类型）
3. 个性化学习路径规划和资源推送
4. 智能辅导（可选加分项）
5. 学习效果评估（可选加分项）

### 1.3 改造可行性
✅ 项目已有成熟的多智能体架构，可直接复用
✅ ToolRegistration机制便于新增教育工具
✅ RAG系统可用于学习资料检索
✅ 前后端分离架构便于扩展

---

## 二、系统架构设计

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────────────┐
│                        Vue 3 Frontend                            │
│  ┌─────────────────────────────────────────────────────────────┐│
│  │   学习助手界面                                                ││
│  │   - 对话式交互                                                ││
│  │   - 学习资源展示                                              ││
│  │   - 学习进度跟踪                                              ││
│  └─────────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                     Spring AI (后端服务层)                       │
│  ┌─────────────────────────────────────────────────────────────┐│
│  │                    MultiAgent System                        ││
│  │                                                             ││
│  │  ┌──────────────┐    ┌──────────────────────────────┐       ││
│  │  │StudentProfile│    │   ResourceGeneratorAgents   │       ││
│  │  │   Agent      │───▶│  ┌───────┐ ┌───────┐ ┌────┐│       ││
│  │  │  (画像构建)   │    │  │ Doc   │ │ Mind  │ │Quiz││       ││
│  │  └──────────────┘    │  │Agent  │ │Map    │ │Agent││       ││
│  │         │            │  └───────┘ │Agent  │ └────┘│       ││
│  │         ▼            │  ┌───────┐  └───────┘       │       ││
│  │  ┌──────────────┐    │  │ Video │  ┌───────┐       │       ││
│  │  │  PathPlanning│◀───│  │Agent  │  │ Case  │       │       ││
│  │  │   Agent      │    │  └───────┘  │Agent  │       │       ││
│  │  │  (路径规划)   │    │             └───────┘       │       ││
│  │  └──────────────┘    └──────────────────────────────┘       ││
│  │         │                           │                       ││
│  │         ▼                           ▼                       ││
│  │  ┌──────────────┐    ┌──────────────────────────────┐       ││
│  │  │ResourcePush  │    │   ToolRegistration          │       ││
│  │  │   Agent      │    │  ┌────────────────────┐    │       ││
│  │  │  (资源推送)   │    │  │ DocGenerationTool  │    │       ││
│  │  └──────────────┘    │  │ MindMapGenerationTool    │       ││
│  │                      │  │ QuizGenerationTool │    │       ││
│  │  ┌──────────────┐    │  │ VideoScriptTool   │    │       ││
│  │  │ SmartTutor   │    │  │ PPTGenerationTool │    │       ││
│  │  │   Agent (可选)│    │  │ ...              │    │       ││
│  │  └──────────────┘    │  └────────────────────┘    │       ││
│  └───────────────────────┴──────────────────────────┘       ││
│                              │                                │
│                              ▼                                │
│  ┌───────────────────────────────────────────────────────────┐│
│  │                     RAG System                            ││
│  │   学习资料向量检索 / 知识库管理                            ││
│  └───────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────────┘
```

### 2.2 智能体职责划分

| 智能体 | 职责 | 输入 | 输出 |
|--------|------|------|------|
| **StudentProfileAgent** | 对话式构建学习画像 | 学生专业/目标/历史 | 6维度画像JSON |
| **DocAgent** | 生成课程讲解文档 | 知识点/课程大纲 | Markdown/WORD |
| **MindMapAgent** | 生成思维导图 | 知识点列表 | XMind/JSON |
| **QuizAgent** | 生成练习题库 | 知识点/难度 | JSON题库 |
| **VideoAgent** | 生成视频/动画脚本 | 知识点/内容 | 视频脚本 |
| **CaseAgent** | 生成实操案例 | 知识点/技能目标 | 案例文档 |
| **PathPlanningAgent** | 规划学习路径 | 画像/资源 | 学习路径表 |
| **ResourcePushAgent** | 精准推送资源 | 画像/路径 | 推荐资源列表 |
| **SmartTutorAgent** (可选) | 智能答疑辅导 | 学生问题 | 多模态解答 |

---

## 三、改造实施计划

### 3.1 第一阶段：核心框架搭建

**目标**：建立基础智能体和资源生成能力

| 序号 | 模块 | 文件位置 | 核心功能 |
|------|------|----------|----------|
| 1 | StudentProfileAgent | `agent/profile/StudentProfileAgent.java` | 对话式6维度画像构建 |
| 2 | DocAgent | `agent/resource/DocAgent.java` | 课程文档生成 |
| 3 | MindMapAgent | `agent/resource/MindMapAgent.java` | 思维导图生成 |
| 4 | QuizAgent | `agent/resource/QuizAgent.java` | 习题题库生成 |
| 5 | LearningResourceTool | `tools/LearningResourceTool.java` | 文档/PPT生成工具 |

**新增工具类**：
- `DocGenerationTool` - 文档生成（Markdown/WORD/PPT）
- `MindMapGenerationTool` - 思维导图生成
- `QuizGenerationTool` - 题库生成

---

### 3.2 第二阶段：多智能体协同

**目标**：实现Agent间协作机制

| 序号 | 模块 | 文件位置 | 核心功能 |
|------|------|----------|----------|
| 1 | MultiAgentCoordinator | `agent/coordinator/MultiAgentCoordinator.java` | 协调多Agent工作 |
| 2 | LearningManus | `agent/learning/LearningManus.java` | 学习助手主入口 |
| 3 | AgentCommunication | `agent/communication/*` | Agent间通信机制 |

**协同流程**：
```
用户需求 → LearningManus
    │
    ├─▶ StudentProfileAgent (构建画像)
    │         │
    │         ▼
    ├─▶ MultiAgentCoordinator (协调)
    │         │
    │         ├─▶ DocAgent ──┐
    │         ├─▶ MindMapAgent ─┼─▶ 资源组合
    │         ├─▶ QuizAgent ──┤
    │         └─▶ VideoAgent ──┘
    │
    └─▶ PathPlanningAgent (规划路径)
```

---

### 3.3 第三阶段：学习路径规划

**目标**：实现个性化路径规划和资源推送

| 序号 | 模块 | 文件位置 | 核心功能 |
|------|------|----------|----------|
| 1 | PathPlanningAgent | `agent/planning/PathPlanningAgent.java` | 学习路径规划 |
| 2 | ResourcePushAgent | `agent/planning/ResourcePushAgent.java` | 基于画像推送资源 |
| 3 | ProgressTracker | `service/ProgressTracker.java` | 学习进度跟踪 |

---

### 3.4 第四阶段（加分项）

**目标**：智能辅导和学习效果评估

| 序号 | 模块 | 核心功能 |
|------|------|----------|
| 1 | SmartTutorAgent | 多模态答疑（文字+图解+视频） |
| 2 | EffectivenessEvaluator | 学习效果实时评估 |
| 3 | MultimodalAnswerGenerator | 多模态解答生成 |

---

## 四、学习画像维度设计

### 4.1 六维度画像

```json
{
  "studentProfile": {
    "knowledgeBase": {
      "major": "计算机科学",
      "courses": ["数据结构", "算法"],
      "masteryLevel": "了解/掌握/精通"
    },
    "cognitiveStyle": {
      "learningMode": "视觉/听觉/动手",
      "informationProcess": "序列/整体"
    },
    "errorPronePoints": {
      "weakTopics": ["递归", "动态规划"],
      "commonMistakes": ["边界条件处理"]
    },
    "learningGoals": {
      "shortTerm": "通过期末考试",
      "longTerm": "求职BAT",
      "targetSkills": ["算法面试", "项目开发"]
    },
    "learningProgress": {
      "completedTopics": ["数组", "链表"],
      "currentTopic": "树",
      "estimatedCompletion": "60%"
    },
    "learningPreferences": {
      "contentFormat": ["视频", "文档", "实践"],
      "difficulty": "基础/进阶/拔高",
      "timeAvailable": "每天2小时"
    }
  }
}
```

---

## 五、资源类型设计

### 5.1 五种个性化学习资源

| 资源类型 | 生成Agent | 输出格式 | 示例 |
|----------|-----------|----------|------|
| 课程讲解文档 | DocAgent | Markdown/WORD | 知识点详解、概念说明 |
| 思维导图 | MindMapAgent | XMind/JSON | 课程知识结构图 |
| 练习题库 | QuizAgent | JSON | 选择题、判断题、简答题 |
| 多模态视频/动画 | VideoAgent | 脚本+描述 | 知识点动画演示 |
| 实操案例 | CaseAgent | 项目代码 | 编程练习、实验项目 |

---

## 六、关键接口设计

### 6.1 后端API

| 接口 | 方法 | 功能 |
|------|------|------|
| `/api/learning/profile` | POST | 构建学习画像 |
| `/api/learning/generate` | POST | 生成学习资源 |
| `/api/learning/plan` | POST | 规划学习路径 |
| `/api/learning/push` | POST | 推送学习资源 |
| `/api/learning/tutor` | POST | 智能答疑 |
| `/api/learning/evaluate` | POST | 学习效果评估 |

---

## 七、技术实现要点

### 7.1 复用现有框架
- **BaseAgent**：继承实现各学习Agent
- **ToolRegistration**：新增教育相关工具注册
- **RAG系统**：用于学习资料的检索增强

### 7.2 新增依赖
```xml
<!-- 文档生成 -->
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
</dependency>

<!-- XMind SDK (如需要) -->
<dependency>
    <groupId>org.xmind</groupId>
    <artifactId>xmind-sdk</artifactId>
</dependency>
```

---

## 八、工程量估算

| 阶段 | 代码量 | 说明 |
|------|--------|------|
| 第一阶段 | ~1400行 | 核心Agent和工具类 |
| 第二阶段 | ~750行 | 多Agent协同 |
| 第三阶段 | ~600行 | 路径规划和推送 |
| 加分项 | ~850行 | 智能辅导和评估 |
| **总计** | **~3600行** | |

---

## 九、实施建议

### 9.1 最小可行系统
完成基本功能最少需要：
1. StudentProfileAgent（对话式画像）
2. 3种资源生成Agent（Doc + MindMap + Quiz）
3. MultiAgentCoordinator（多Agent协同）

### 9.2 优先级排序
1. **P0**：StudentProfileAgent - 画像是基础
2. **P1**：DocAgent + QuizAgent - 快速产出
3. **P1**：MultiAgentCoordinator - 核心要求
4. **P2**：MindMapAgent - 可视化学习资料
5. **P2**：PathPlanningAgent - 核心功能
6. **P3**：VideoAgent + CaseAgent - 多模态
7. **P4**：加分项功能

---

## 十、目录结构规划

```
src/main/java/com/qluasds/travelplanner/
├── agent/
│   ├── BaseAgent.java (已有)
│   ├── PlnnerManus.java (已有)
│   ├── ToolCallAgent.java (已有)
│   │
│   ├── profile/
│   │   └── StudentProfileAgent.java      [新增]
│   │
│   ├── resource/
│   │   ├── DocAgent.java                 [新增]
│   │   ├── MindMapAgent.java             [新增]
│   │   ├── QuizAgent.java                [新增]
│   │   ├── VideoAgent.java               [新增]
│   │   └── CaseAgent.java                [新增]
│   │
│   ├── planning/
│   │   ├── PathPlanningAgent.java        [新增]
│   │   └── ResourcePushAgent.java        [新增]
│   │
│   ├── coordinator/
│   │   └── MultiAgentCoordinator.java    [新增]
│   │
│   ├── tutor/
│   │   └── SmartTutorAgent.java          [新增-可选]
│   │
│   └── learning/
│       └── LearningManus.java            [新增-主入口]
│
├── tools/
│   ├── DocGenerationTool.java            [新增]
│   ├── MindMapGenerationTool.java        [新增]
│   ├── QuizGenerationTool.java           [新增]
│   ├── VideoScriptTool.java              [新增]
│   └── PPTGenerationTool.java            [新增]
│
├── domain/
│   ├── entity/
│   │   └── StudentProfile.java           [新增]
│   └── dto/
│       ├── LearningRequest.java          [新增]
│       └── LearningResource.java         [新增]
│
└── controller/
    └── LearningController.java           [新增]
```
