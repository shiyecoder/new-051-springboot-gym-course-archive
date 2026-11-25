package com.gym.fit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gym.fit.entity.PackageProduct;
import org.apache.ibatis.annotations.Mapper;

/** PackageProduct 数据访问（单表 CRUD 由 MyBatis-Plus 提供） */
@Mapper
public interface PackageProductMapper extends BaseMapper<PackageProduct> {
}
