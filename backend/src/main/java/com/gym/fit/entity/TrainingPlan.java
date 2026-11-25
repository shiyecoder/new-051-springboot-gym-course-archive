package com.gym.fit.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 训练计划 */
@Data
@TableName("training_plan")
public class TrainingPlan {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 计划编号 */
    private String planNo;

    /** 会员 */
    private Long memberId;

    /** 教练 */
    private Long coachId;

    /** 周期开始 */
    private LocalDate cycleStart;

    /** 周期周数 */
    private Integer cycleWeeks;

    /** 每周安排 JSON */
    private String content;

    /** 阶段目标 */
    private String target;

    /** 1 进行中 2 已完成 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
