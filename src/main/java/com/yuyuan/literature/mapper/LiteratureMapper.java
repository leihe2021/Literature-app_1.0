package com.yuyuan.literature.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yuyuan.literature.dto.LiteratureQueryRequest;
import com.yuyuan.literature.entity.Literature;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LiteratureMapper extends BaseMapper<Literature> {

    List<Literature> selectByQuery(@Param("req") LiteratureQueryRequest request);

    Long countByQuery(@Param("req") LiteratureQueryRequest request);
}