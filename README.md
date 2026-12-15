# 基于SpringBoot+Vue的健身房私教课程与体测档案系统

**项目编号** `NEW-051`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-051，基于SpringBoot+Vue的健身房私教课程与体测档案系统」。具体材料以回复为准。

## 项目简介

把会员体测档案、私教课包、约课消课、训练计划、效果对比串起来，每次体测自动生成对比图，教练按目标制定计划，续课有数据支撑。

健身房卖私教课靠教练口头承诺，课包剩几节、谁上的课、效果如何，会员和店长各说各话。体测数据只写在纸上，三个月后对比不出变化，续课也就没说服力。

#### 适用角色

- **会员**　约课、查看体测对比与训练计划、评价教练。
- **私教**　维护档期、上课消课、制定计划、录入体测。
- **店长**　教练管理、课包定价、业绩统计。

#### 核心功能

**体测与档案**

- **体测录入**　体重、体脂、围度、动作评估。
- **对比图**　历次数据折线 + 部位变化。
- **达标评估**　按目标判断是否达标。

**课包与约课**

- **课包购买**　按节数定价，生成课时账户。
- **爽约规则**　提前 4 小时可取消，之后照扣。

**训练计划**

- **计划制定**　按周安排动作与强度。
- **执行记录**　每次课勾选完成项。
- **调整**　复测后调整下周期计划。

#### 业务流程与规则

**核心业务流程**

会员入会做首次体测，记录体重、体脂、围度与基础动作评估。购买私教课包，生成课时账户。教练按目标制定 4 周训练计划。会员约课，教练上课后确认消课。每 4 周复测，生成对比图与达标情况。课包不足时提醒续课，附训练成果。

**关键业务规则**

课包过期不可约课，续费可激活。提前 4 小时取消不扣课，之后取消视为爽约扣 1 节。同一教练同一时段只能约一名会员。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **健身会员**　相关记录包括姓名、电话、性别、目标、入会日期、责任教练。
- **体测记录**　相关记录包括会员、体测日期、体重 kg、肌肉量 kg、腰围 cm、深蹲评估分、记录教练。
- **私教课包**　相关记录包括会员、教练、总节数、已用、金额、有效期、有效、用完、过期。
- **约课记录**　相关记录包括课包、会员、教练、上课时间、待上、已完成、已取消、爽约、教练课后记录。
- **训练计划**　相关记录包括会员、教练、周期开始、周期周数、每周安排 JSON、阶段目标。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用健身会员、体测记录、私教课包定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-051/10.jpg)

### 功能要点

- 体测与档案

- 课包与约课

- 训练计划

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-051」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
