# 基于SpringBoot+Vue的中医理疗馆预约与疗程管理系统

**项目编号** `NEW-004`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-004，基于SpringBoot+Vue的中医理疗馆预约与疗程管理系统」。具体材料以回复为准。

## 项目简介

把项目、技师、排班、预约、疗程卡、到店核销连成一体：顾客在线选项目与技师时段，到店扫码核销扣次，卡余额与到期日实时可查，馆方可按技师与项目统计上座率。

推拿、针灸、拔罐这类理疗项目以疗程卡为主，顾客办了卡之后还剩几次、什么时候到期、哪个技师做的，全靠纸质本记录。技师排班和顾客预约靠微信来回确认，经常撞单或空档。

#### 适用角色

- **顾客**　浏览项目、预约技师时段、查看疗程卡余额、评价。
- **技师**　维护排班、查看当日预约、登记服务记录。
- **前台**　核销疗程卡、代客预约、处理改约与退卡。
- **馆长**　项目管理、技师管理、营收与上座率统计。

#### 核心功能

**项目与技师**

- **项目管理**　增删改项目，设置时长、价格、适用症状。
- **技师管理**　录入资质、擅长项目，离职后不可再被预约。
- **排班维护**　按周批量设置可约时段，支持临时停用。

**顾客预约**

- 顾客端的核心路径，要求时段选择直观。
- **项目浏览**　按症状或分类找项目，展示时长与价格。
- **选技师选时段**　日历 + 时段网格，已约时段置灰。
- **下单支付**　新客购卡或单次支付，老客可直接扣次。
- **改约取消**　开始前 2 小时可自助改约，超时需联系前台。

**到店核销**

- 前台操作，要求快且防重复扣次。
- **扫码核销**　扫预约码，展示卡余额与本次扣次。
- **代客预约**　前台可为电话客户代下单。
- **爽约处理**　超时未到标记爽约，按规则扣次或免责。
- **退卡**　按剩余次数折算退款，需馆长审批。

**经营统计**

- **技师上座率**　已约时段 / 可约时段，按周统计。
- **项目销量**　按项目统计核销次数与金额。
- **卡到期提醒**　30 天内到期的卡批量推送续卡。

#### 业务流程与规则

**核心业务流程**

馆长维护理疗项目（时长、价格、适用症状）与技师档案。技师提交每周可预约时段，前台确认后对外开放。顾客选择项目与技师，挑选空闲时段下单，新客需先购卡。到店后前台扫码核销，扣减疗程卡次数并生成服务记录。服务完成后顾客评价，评价计入技师星级。卡内次数不足或临近到期，系统自动提醒续卡。

**关键业务规则**

同一技师同一时段只能有一个有效预约。疗程卡过期后不可核销，可申请延期一次（需馆长审批）。预约开始前 2 小时内取消视为爽约，按规则扣 1 次。退卡按剩余次数 × 单次价 × 0.8 折算，已用次数不退。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **理疗项目**　相关记录包括项目名称、分类、单次时长、单次价格、适用症状、上架、下架。
- **技师档案**　相关记录包括关联账号、姓名、资格证书编号、擅长项目 ID 列表、星级、在职、离职。
- **技师排班**　相关记录包括技师、日期、开始、结束、可约、已约、已锁、停用。
- **预约单**　相关记录包括预约号、顾客、技师、项目、占用时段、预约日期、待服务、已完成、已取消、已爽约。
- **疗程卡**　相关记录包括卡号、持卡人、适用项目、总次数、已用次数、购卡金额、到期日。
- **服务记录**　相关记录包括关联预约、扣次卡、技师、服务时间、服务内容与手法记录、顾客评价。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-004/10.jpg)

### 功能要点

- 项目与技师

- 顾客预约

- 到店核销

- 经营统计

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-004」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
