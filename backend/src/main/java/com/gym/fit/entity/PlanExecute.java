package com.gym.fit.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 计划执行记录 */
@Data
@TableName("plan_execute")
public class PlanExecute {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 计划 */
    private Long planId;

    /** 会员 */
    private Long memberId;

    /** 对应课程 */
    private Long bookingId;

    /** 执行日期 */
    private LocalDate execDate;

    /** 第几周 */
    private Integer weekNo;

    /** 完成动作 */
    private String doneItems;

    /** 完成度 % */
    private Integer completion;

    /** 教练点评 */
    private String coachNote;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
