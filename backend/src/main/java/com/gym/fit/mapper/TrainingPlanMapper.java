package com.gym.fit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gym.fit.entity.TrainingPlan;
import org.apache.ibatis.annotations.Mapper;

/** TrainingPlan 数据访问（单表 CRUD 由 MyBatis-Plus 提供） */
@Mapper
public interface TrainingPlanMapper extends BaseMapper<TrainingPlan> {
}
