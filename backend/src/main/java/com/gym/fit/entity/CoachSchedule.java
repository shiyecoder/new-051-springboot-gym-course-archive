package com.gym.fit.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 教练档期 */
@Data
@TableName("coach_schedule")
public class CoachSchedule {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 教练 */
    private Long coachId;

    /** 日期 */
    private LocalDate workDate;

    /** 开始时间 HH:mm */
    private String startTime;

    /** 结束时间 HH:mm */
    private String endTime;

    /** 可约人数 */
    private Integer capacity;

    /** 已约人数 */
    private Integer booked;

    /** 1 可约 2 已满 3 停课 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
