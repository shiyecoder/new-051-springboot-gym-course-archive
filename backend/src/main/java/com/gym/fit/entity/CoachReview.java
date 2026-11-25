package com.gym.fit.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 课程评价 */
@Data
@TableName("coach_review")
public class CoachReview {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会员 */
    private Long memberId;

    /** 教练 */
    private Long coachId;

    /** 对应课程 */
    private Long bookingId;

    /** 评分 1-5 */
    private Integer score;

    /** 评价内容 */
    private String content;

    /** 教练回复 */
    private String reply;

    /** 回复时间 */
    private LocalDateTime replyTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
