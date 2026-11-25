package com.gym.fit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gym.fit.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/** SysUser 数据访问（单表 CRUD 由 MyBatis-Plus 提供） */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
